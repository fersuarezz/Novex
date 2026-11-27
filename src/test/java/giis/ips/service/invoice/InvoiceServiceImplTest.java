package giis.ips.service.invoice;

import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.service.audit.AuditLog;
import giis.ips.config.InvoiceFees;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.PayerDto;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.course.CourseSubscriptionDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceImplTest {

    private static final BigDecimal CUOTA = new BigDecimal("30.00");
    private static final BigDecimal RECARGO = new BigDecimal("0.05");
    private static final Set<DayOfWeek> LUNES_Y_MIERCOLES = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY);

    private static final long CLIENTE_ID = 10L;
    private static final long NATACION_ID = 1L;
    private static final long PADEL_ID = 2L;
    private static final long RECIBO_ID = 7L;
    private static final long REEMISION_ID = 8L;
    private static final long LOTE_ID = 3L;

    private static final Course NATACION = curso(NATACION_ID, "Natacion", LocalDate.of(2026, 9, 1),
            LocalDate.of(2026, 12, 18));
    private static final Course PADEL = curso(PADEL_ID, "Padel", LocalDate.of(2026, 9, 1),
            LocalDate.of(2027, 1, 29));

    @Mock
    private AuditLog auditLog;

    @Mock
    private InvoiceDao invoiceDao;
    @Mock
    private CourseDao courseDao;
    @Mock
    private CourseSubscriptionDao subscriptionDao;
    @Mock
    private ClientDao clientDao;
    @Mock
    private ReceiptDao receiptDao;

    private long siguienteId;

    @BeforeEach
    void setUp() {
        siguienteId = 100L;
    }

    @Test
    void elRecibo10DeSeptiembreNoIncluyeElCursoAlQueSeApuntaEl11() throws ApplicationException {
        clienteActivo();
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 9, 1), SubscriptionStatus.ACTIVE));
        when(courseDao.findByIds(List.of(NATACION_ID))).thenReturn(List.of(NATACION));
        yaCobrado();
        insertDevuelveIds();

        ReceiptDto recibo = servicio(LocalDate.of(2026, 9, 10)).generateReceipt(CLIENTE_ID);

        assertEquals(RECIBO_ID, recibo.id());
        assertEquals(CLIENTE_ID, recibo.clientId());
        assertEquals(LocalDate.of(2026, 9, 10), recibo.issueDate());
        assertEquals(LocalDate.of(2026, 9, 1), recibo.valueDate());
        assertNull(recibo.batchId());
        assertEquals(ReceiptStatus.GENERATED, recibo.status());
        assertEquals(List.of("Natacion - septiembre 2026"), conceptos(recibo));
    }

    @Test
    void elReciboSiguienteIncluyeComoRetroactivaElMesQueFaltabaYElMesActual() throws ApplicationException {
        clienteActivo();
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 9, 1), SubscriptionStatus.ACTIVE),
                inscripcion(PADEL_ID, LocalDate.of(2026, 9, 11), SubscriptionStatus.ACTIVE));
        when(courseDao.findByIds(List.of(NATACION_ID, PADEL_ID))).thenReturn(List.of(NATACION, PADEL));
        yaCobrado(factura(NATACION_ID, YearMonth.of(2026, 9)));
        insertDevuelveIds();

        ReceiptDto recibo = servicio(LocalDate.of(2026, 10, 5)).generateReceipt(CLIENTE_ID);

        assertEquals(LocalDate.of(2026, 10, 1), recibo.valueDate());
        assertEquals(List.of(
                "Natacion - octubre 2026",
                "Cuota retroactiva: Padel - septiembre 2026",
                "Padel - octubre 2026"), conceptos(recibo));
        assertEquals(List.of(YearMonth.of(2026, 10), YearMonth.of(2026, 9), YearMonth.of(2026, 10)),
                recibo.lines().stream().map(InvoiceDto::period).toList());
        assertEquals(new BigDecimal("90.00"), recibo.total());
        recibo.lines().forEach(linea -> {
            assertEquals(LocalDate.of(2026, 10, 5), linea.issueDate());
            assertEquals(LocalDate.of(2026, 10, 1), linea.valueDate());
            assertEquals(CUOTA, linea.amount());
            assertEquals(LUNES_Y_MIERCOLES, linea.activeDays());
            assertEquals(RECIBO_ID, linea.receiptId());
        });
    }

    @Test
    void noCobraLosMesesAntesDeQueEmpieceElCursoNiDespuesDeQueTermine() throws ApplicationException {
        Course invierno = curso(NATACION_ID, "Natacion", LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 18));
        clienteActivo();
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 10, 1), SubscriptionStatus.ACTIVE));
        when(courseDao.findByIds(List.of(NATACION_ID))).thenReturn(List.of(invierno));
        yaCobrado();
        insertDevuelveIds();

        ReceiptDto recibo = servicio(LocalDate.of(2027, 2, 3)).generateReceipt(CLIENTE_ID);

        assertEquals(List.of(YearMonth.of(2026, 11), YearMonth.of(2026, 12)),
                recibo.lines().stream().map(InvoiceDto::period).toList());
    }

    @Test
    void noCobraLasInscripcionesEnListaDeEspera() {
        clienteActivo();
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 9, 1), SubscriptionStatus.WAITLIST));
        when(courseDao.findByIds(List.of())).thenReturn(List.of());
        yaCobrado();

        assertThrows(ValidationException.class, () -> servicio(LocalDate.of(2026, 10, 5)).generateReceipt(CLIENTE_ID));
        verify(receiptDao, never()).insert(anyLong());
        verify(invoiceDao, never()).insert(anyLong(), any());
    }

    @Test
    void siYaEstaTodoCobradoNoGeneraRecibo() {
        clienteActivo();
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 9, 1), SubscriptionStatus.ACTIVE));
        when(courseDao.findByIds(List.of(NATACION_ID))).thenReturn(List.of(NATACION));
        yaCobrado(factura(NATACION_ID, YearMonth.of(2026, 9)), factura(NATACION_ID, YearMonth.of(2026, 10)));

        assertThrows(ValidationException.class, () -> servicio(LocalDate.of(2026, 10, 20)).generateReceipt(CLIENTE_ID));
        verify(receiptDao, never()).insert(anyLong());
        verify(invoiceDao, never()).insert(anyLong(), any());
    }

    @Test
    void generaUnReciboConUnaFacturaPorLinea() throws ApplicationException {
        clienteActivo();
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 9, 11), SubscriptionStatus.ACTIVE));
        when(courseDao.findByIds(List.of(NATACION_ID))).thenReturn(List.of(NATACION));
        yaCobrado();
        insertDevuelveIds();

        servicio(LocalDate.of(2026, 10, 5)).generateReceipt(CLIENTE_ID);

        ArgumentCaptor<NewInvoiceDto> lineas = ArgumentCaptor.forClass(NewInvoiceDto.class);
        verify(receiptDao).insert(CLIENTE_ID);
        verify(invoiceDao, times(2)).insert(eq(RECIBO_ID), lineas.capture());
        assertEquals(List.of(YearMonth.of(2026, 9), YearMonth.of(2026, 10)),
                lineas.getAllValues().stream().map(NewInvoiceDto::period).toList());
    }

    @Test
    void generateReceiptFallaSiElClienteNoExiste() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> servicio(LocalDate.of(2026, 10, 5)).generateReceipt(CLIENTE_ID));
    }

    @Test
    void listByMonthAgrupaLasFacturasPorRecibo() {
        InvoiceDto a1 = factura(1L, 4L, 20L, LocalDate.of(2026, 10, 5), NATACION_ID, YearMonth.of(2026, 10));
        InvoiceDto b1 = factura(2L, 5L, 21L, LocalDate.of(2026, 10, 5), NATACION_ID, YearMonth.of(2026, 10));
        InvoiceDto a2 = factura(3L, 4L, 20L, LocalDate.of(2026, 10, 5), PADEL_ID, YearMonth.of(2026, 10));
        InvoiceDto a3 = factura(4L, 4L, 22L, LocalDate.of(2026, 10, 20), PADEL_ID, YearMonth.of(2026, 9));
        when(invoiceDao.findByIssueMonth(YearMonth.of(2026, 10))).thenReturn(List.of(a1, b1, a2, a3));
        when(receiptDao.findByIds(Set.of(20L, 21L, 22L))).thenReturn(List.of(
                new Receipt(20L, 4L, LOTE_ID, ReceiptStatus.ISSUED, null, null, 0, null),
                new Receipt(21L, 5L, null, ReceiptStatus.GENERATED, null, null, 0, null),
                new Receipt(22L, 4L, null, ReceiptStatus.GENERATED, null, null, 0, null)));

        List<ReceiptDto> recibos = servicio(LocalDate.of(2026, 10, 25)).listByMonth(YearMonth.of(2026, 10));

        assertEquals(List.of(
                new ReceiptDto(20L, 4L, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1), LOTE_ID,
                        ReceiptStatus.ISSUED, null, null, 0, null, List.of(a1, a2)),
                new ReceiptDto(21L, 5L, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1), null,
                        ReceiptStatus.GENERATED, null, null, 0, null, List.of(b1)),
                new ReceiptDto(22L, 4L, LocalDate.of(2026, 10, 20), LocalDate.of(2026, 10, 1), null,
                        ReceiptStatus.GENERATED, null, null, 0, null, List.of(a3))),
                recibos);
    }

    @Test
    void listByClientAgrupaSusFacturasPorRecibo() {
        InvoiceDto septiembre = factura(1L, CLIENTE_ID, 20L, LocalDate.of(2026, 9, 10), NATACION_ID, YearMonth.of(2026, 9));
        InvoiceDto octubre1 = factura(2L, CLIENTE_ID, 21L, LocalDate.of(2026, 10, 5), NATACION_ID, YearMonth.of(2026, 10));
        InvoiceDto octubre2 = factura(3L, CLIENTE_ID, 21L, LocalDate.of(2026, 10, 5), PADEL_ID, YearMonth.of(2026, 10));
        when(invoiceDao.findByClient(CLIENTE_ID)).thenReturn(List.of(septiembre, octubre1, octubre2));
        when(receiptDao.findByIds(Set.of(20L, 21L))).thenReturn(List.of(
                new Receipt(20L, CLIENTE_ID, LOTE_ID, ReceiptStatus.ISSUED, null, null, 0, null),
                new Receipt(21L, CLIENTE_ID, null, ReceiptStatus.GENERATED, null, null, 0, null)));

        List<ReceiptDto> recibos = servicio(LocalDate.of(2026, 10, 25)).listByClient(CLIENTE_ID);

        assertEquals(List.of(List.of(septiembre), List.of(octubre1, octubre2)),
                recibos.stream().map(ReceiptDto::lines).toList());
        assertEquals(Arrays.asList(LOTE_ID, null), recibos.stream().map(ReceiptDto::batchId).toList());
    }

    @Test
    void reclamarDejaElDevueltoReclamadoYSuReemisionSinGenerarConSusCuotasYUnRecargoDelCincoPorCiento()
            throws ApplicationException {
        InvoiceDto natacion = factura(1L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 9, 15), NATACION_ID,
                YearMonth.of(2026, 9));
        InvoiceDto padel = factura(2L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 9, 15), PADEL_ID,
                YearMonth.of(2026, 9));
        guardado(ReceiptStatus.RETURNED, 0, null);
        when(receiptDao.reclaim(RECIBO_ID)).thenReturn(true);
        lineas(natacion, padel);

        NotGeneratedReceiptDto reemision = servicio(LocalDate.of(2026, 11, 17)).reclaimReceipt(RECIBO_ID);

        assertEquals(ReceiptStatus.NOT_GENERATED, reemision.status());
        assertEquals(RECIBO_ID, reemision.reissueOfId());
        assertEquals(1, reemision.claim(), "Primera reclamación");
        assertEquals(LocalDate.of(2026, 11, 17), reemision.issueDate());
        assertEquals(LocalDate.of(2026, 9, 1), reemision.valueDate());
        assertEquals(List.of(LocalDate.of(2026, 11, 17), LocalDate.of(2026, 11, 17)),
                reemision.lines().stream().map(NewInvoiceDto::issueDate).toList());
        assertEquals(new BigDecimal("3.00"), reemision.surcharge());
        assertEquals(new BigDecimal("63.00"), reemision.total());
        verify(receiptDao, never()).insertReissue(anyLong(), anyLong(), anyInt(), any());
        verify(invoiceDao, never()).copyToReceipt(anyLong(), anyLong(), any());
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_RECLAIMED, RECIBO_ID, AuditDetails.of(
                "clientId", CLIENTE_ID, "reason", "Sin fondos", "claim", 1, "surcharge", new BigDecimal("3.00"),
                "total", new BigDecimal("63.00")));
    }

    @Test
    void reclamarUnaReemisionDevueltaEsOtraReclamacionYSumaElRecargoAlQueYaTenia() throws ApplicationException {
        guardado(ReceiptStatus.RETURNED, 1, new BigDecimal("1.50"));
        when(receiptDao.reclaim(RECIBO_ID)).thenReturn(true);
        lineas(factura(1L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 10, 20), NATACION_ID, YearMonth.of(2026, 9)));

        NotGeneratedReceiptDto reemision = servicio(LocalDate.of(2026, 11, 17)).reclaimReceipt(RECIBO_ID);

        assertEquals(2, reemision.claim(), "Reemite un recibo que ya era una reclamación");
        // 5 % de los 31,50 € devueltos: 1,575, que se redondea a 1,58, más el 1,50 que ya tenía
        assertEquals(new BigDecimal("3.08"), reemision.surcharge());
        assertEquals(new BigDecimal("33.08"), reemision.total());
    }

    @Test
    void reclamarUnReciboQueNoExisteLanzaNoEncontrado() {
        when(receiptDao.findByIds(List.of(RECIBO_ID))).thenReturn(List.of());

        assertThrows(NotFoundException.class, () -> servicio(LocalDate.of(2026, 11, 17)).reclaimReceipt(RECIBO_ID));
        verify(receiptDao, never()).reclaim(anyLong());
    }

    @Test
    void soloSePuedenReclamarLosRecibosDevueltos() {
        for (ReceiptStatus estado : List.of(ReceiptStatus.GENERATED, ReceiptStatus.ISSUED, ReceiptStatus.COLLECTED,
                ReceiptStatus.RECLAIMED)) {
            guardado(estado, 0, null);

            assertThrows(ValidationException.class,
                    () -> servicio(LocalDate.of(2026, 11, 17)).reclaimReceipt(RECIBO_ID), estado.name());
        }
        verify(receiptDao, never()).reclaim(anyLong());
    }

    @Test
    void siOtroLoHaReclamadoEntretantoFalla() {
        guardado(ReceiptStatus.RETURNED, 0, null);
        when(receiptDao.reclaim(RECIBO_ID)).thenReturn(false);

        assertThrows(ValidationException.class, () -> servicio(LocalDate.of(2026, 11, 17)).reclaimReceipt(RECIBO_ID));
    }

    @Test
    void generarLaReemisionDeUnReclamadoLaGuardaGeneradaConLoCalculado() throws ApplicationException {
        InvoiceDto natacion = factura(1L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 9, 15), NATACION_ID,
                YearMonth.of(2026, 9));
        InvoiceDto padel = factura(2L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 9, 15), PADEL_ID,
                YearMonth.of(2026, 9));
        guardado(ReceiptStatus.RECLAIMED, 0, null);
        lineas(natacion, padel);
        reemisionGuardada(1, new BigDecimal("3.00"), LocalDate.of(2026, 11, 18), natacion, padel);

        ReceiptDto reemision = servicio(LocalDate.of(2026, 11, 18)).generateReissue(RECIBO_ID);

        verify(invoiceDao).copyToReceipt(RECIBO_ID, REEMISION_ID, LocalDate.of(2026, 11, 18));
        assertEquals(REEMISION_ID, reemision.id());
        assertEquals(ReceiptStatus.GENERATED, reemision.status());
        assertNull(reemision.batchId());
        assertEquals(RECIBO_ID, reemision.reissueOfId());
        assertEquals(1, reemision.claim());
        assertEquals(LocalDate.of(2026, 11, 18), reemision.issueDate(), "Emisión del día en que se genera");
        assertEquals(LocalDate.of(2026, 9, 1), reemision.valueDate());
        assertEquals(new BigDecimal("63.00"), reemision.total());
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.RECEIPT_REISSUED, REEMISION_ID, AuditDetails.of(
                "clientId", CLIENTE_ID, "reclaimedReceiptId", RECIBO_ID, "claim", 1,
                "invoiceIds", List.of(101L, 102L),
                "concepts", reemision.lines().stream().map(InvoiceDto::concept).toList(),
                "valueDate", LocalDate.of(2026, 9, 1), "surcharge", new BigDecimal("3.00"),
                "total", new BigDecimal("63.00")));
    }

    @Test
    void generarLaReemisionDeUnaReclamacionReclamadaGuardaSuNumeroYSuRecargo() throws ApplicationException {
        InvoiceDto natacion = factura(1L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 10, 20), NATACION_ID,
                YearMonth.of(2026, 9));
        guardado(ReceiptStatus.RECLAIMED, 1, new BigDecimal("1.50"));
        lineas(natacion);
        reemisionGuardada(2, new BigDecimal("3.08"), LocalDate.of(2026, 11, 18), natacion);

        ReceiptDto reemision = servicio(LocalDate.of(2026, 11, 18)).generateReissue(RECIBO_ID);

        assertEquals(2, reemision.claim());
        assertEquals(new BigDecimal("33.08"), reemision.total());
    }

    @Test
    void soloSeGeneraLaReemisionDeLosRecibosReclamados() {
        for (ReceiptStatus estado : List.of(ReceiptStatus.GENERATED, ReceiptStatus.ISSUED, ReceiptStatus.COLLECTED,
                ReceiptStatus.RETURNED)) {
            guardado(estado, 0, null);

            assertThrows(ValidationException.class,
                    () -> servicio(LocalDate.of(2026, 11, 18)).generateReissue(RECIBO_ID), estado.name());
        }
        verify(receiptDao, never()).insertReissue(anyLong(), anyLong(), anyInt(), any());
    }

    @Test
    void laReemisionDeUnReclamadoSoloSeGeneraUnaVez() {
        guardado(ReceiptStatus.RECLAIMED, 0, null);
        when(receiptDao.existsReissueOf(RECIBO_ID)).thenReturn(true);

        assertThrows(ValidationException.class, () -> servicio(LocalDate.of(2026, 11, 18)).generateReissue(RECIBO_ID));
        verify(receiptDao, never()).insertReissue(anyLong(), anyLong(), anyInt(), any());
        verify(invoiceDao, never()).copyToReceipt(anyLong(), anyLong(), any());
    }

    @Test
    void generarLaReemisionDeUnReciboQueNoExisteLanzaNoEncontrado() {
        when(receiptDao.findByIds(List.of(RECIBO_ID))).thenReturn(List.of());

        assertThrows(NotFoundException.class, () -> servicio(LocalDate.of(2026, 11, 18)).generateReissue(RECIBO_ID));
    }

    @Test
    void listPendingReissuesCalculaLaReemisionDeCadaReclamadoSinGuardarNada() {
        long otro = 9L;
        when(receiptDao.findReclaimedWithoutReissue()).thenReturn(List.of(
                new Receipt(RECIBO_ID, CLIENTE_ID, LOTE_ID, ReceiptStatus.RECLAIMED, "Sin fondos", null, 0, null),
                new Receipt(otro, CLIENTE_ID, LOTE_ID, ReceiptStatus.RECLAIMED, "Sin fondos", 6L, 1,
                        new BigDecimal("1.50"))));
        when(invoiceDao.findByReceipts(List.of(RECIBO_ID, otro))).thenReturn(List.of(
                factura(1L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 9, 15), NATACION_ID, YearMonth.of(2026, 9)),
                factura(2L, CLIENTE_ID, otro, LocalDate.of(2026, 10, 20), PADEL_ID, YearMonth.of(2026, 10))));

        List<NotGeneratedReceiptDto> reemisiones = servicio(LocalDate.of(2026, 11, 18)).listPendingReissues();

        assertEquals(List.of(RECIBO_ID, otro), reemisiones.stream().map(NotGeneratedReceiptDto::reissueOfId).toList());
        assertEquals(List.of(1, 2), reemisiones.stream().map(NotGeneratedReceiptDto::claim).toList());
        assertEquals(List.of(new BigDecimal("31.50"), new BigDecimal("33.08")),
                reemisiones.stream().map(NotGeneratedReceiptDto::total).toList());
        assertEquals(List.of(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 1)),
                reemisiones.stream().map(NotGeneratedReceiptDto::valueDate).toList());
        verify(receiptDao, never()).insertReissue(anyLong(), anyLong(), anyInt(), any());
    }

    @Test
    void listPendingReissuesSinReclamadosNoBuscaFacturas() {
        when(receiptDao.findReclaimedWithoutReissue()).thenReturn(List.of());

        assertTrue(servicio(LocalDate.of(2026, 11, 18)).listPendingReissues().isEmpty());
        verifyNoInteractions(invoiceDao);
    }

    @Test
    void searchNotGeneratedIncluyeLasReemisionesSinGenerarDelCliente() {
        when(clientDao.findAll()).thenReturn(List.of(new UserDto(CLIENTE_ID, "Carla", "Soto Mora", true)));
        inscrito();
        when(courseDao.findByIds(List.of())).thenReturn(List.of());
        when(receiptDao.findReclaimedWithoutReissue()).thenReturn(List.of(
                new Receipt(RECIBO_ID, CLIENTE_ID, LOTE_ID, ReceiptStatus.RECLAIMED, "Sin fondos", null, 0, null)));
        InvoiceDto natacion = factura(1L, CLIENTE_ID, RECIBO_ID, LocalDate.of(2026, 9, 15), NATACION_ID,
                YearMonth.of(2026, 9));
        yaCobrado(natacion);
        when(invoiceDao.findByReceipts(List.of(RECIBO_ID))).thenReturn(List.of(natacion));

        List<NotGeneratedReceiptDto> recibos = servicio(LocalDate.of(2026, 11, 18))
                .searchNotGenerated(YearMonth.of(2026, 11), CLIENTE_ID);

        assertEquals(List.of(RECIBO_ID), recibos.stream().map(NotGeneratedReceiptDto::reissueOfId).toList());
    }

    @Test
    void returnSurchargeDevuelveElRecargoConfigurado() {
        assertEquals(RECARGO, servicio(LocalDate.of(2026, 11, 17)).returnSurcharge());
    }

    /**
     * El recibo RECIBO_ID guardado en ese estado; si la reclamación no es 0, es a su vez la reemisión del recibo 6.
     */
    private void guardado(ReceiptStatus estado, int reclamacion, BigDecimal recargo) {
        String motivo = estado == ReceiptStatus.RETURNED || estado == ReceiptStatus.RECLAIMED ? "Sin fondos" : null;
        when(receiptDao.findByIds(List.of(RECIBO_ID))).thenReturn(List.of(new Receipt(RECIBO_ID, CLIENTE_ID, LOTE_ID,
                estado, motivo, reclamacion == 0 ? null : 6L, reclamacion, recargo)));
    }

    private void lineas(InvoiceDto... lineas) {
        when(invoiceDao.findByReceipts(List.of(RECIBO_ID))).thenReturn(List.of(lineas));
    }

    /**
     * Simula el recibo nuevo que guardan los DAO si se les pasan esa reclamación y ese recargo, con las líneas
     * copiadas con la nueva emisión.
     */
    private void reemisionGuardada(int reclamacion, BigDecimal recargo, LocalDate emision, InvoiceDto... devueltas) {
        when(receiptDao.insertReissue(CLIENTE_ID, RECIBO_ID, reclamacion, recargo)).thenReturn(REEMISION_ID);
        List<InvoiceDto> copias = new ArrayList<>();
        for (InvoiceDto linea : devueltas) {
            copias.add(new InvoiceDto(linea.id() + 100, emision, linea.valueDate(), linea.period(), linea.concept(),
                    linea.amount(), linea.activeDays(), CLIENTE_ID, linea.eventId(), REEMISION_ID, null));
        }
        when(invoiceDao.findByReceipts(List.of(REEMISION_ID))).thenReturn(copias);
        when(receiptDao.findByIds(Set.of(REEMISION_ID))).thenReturn(List.of(new Receipt(REEMISION_ID, CLIENTE_ID, null,
                ReceiptStatus.GENERATED, null, RECIBO_ID, reclamacion, recargo)));
    }

    private InvoiceServiceImpl servicio(LocalDate hoy) {
        Clock reloj = Clock.fixed(hoy.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        return new InvoiceServiceImpl(invoiceDao, receiptDao, courseDao, subscriptionDao, clientDao,
                new InvoiceFees(CUOTA, RECARGO), reloj, auditLog);
    }

    private void clienteActivo() {
        when(clientDao.existsActive(CLIENTE_ID)).thenReturn(true);
    }

    private void inscrito(CourseSubscriptionDto... inscripciones) {
        when(subscriptionDao.findCurrentByClient(CLIENTE_ID)).thenReturn(List.of(inscripciones));
    }

    private void yaCobrado(InvoiceDto... facturas) {
        when(invoiceDao.findByClient(CLIENTE_ID)).thenReturn(new ArrayList<>(List.of(facturas)));
    }

    private void insertDevuelveIds() {
        when(receiptDao.insert(CLIENTE_ID)).thenReturn(RECIBO_ID);
        when(invoiceDao.insert(eq(RECIBO_ID), any())).thenAnswer(invocation -> siguienteId++);
    }

    private static List<String> conceptos(ReceiptDto recibo) {
        return recibo.lines().stream().map(InvoiceDto::concept).toList();
    }

    private static CourseSubscriptionDto inscripcion(long cursoId, LocalDate dia, SubscriptionStatus estado) {
        return new CourseSubscriptionDto(cursoId * 10, cursoId, CLIENTE_ID, estado, dia.atTime(10, 0), null);
    }

    private static InvoiceDto factura(long cursoId, YearMonth periodo) {
        return factura(cursoId, CLIENTE_ID, cursoId, periodo.atDay(10), cursoId, periodo);
    }

    private static InvoiceDto factura(long id, long clienteId, long reciboId, LocalDate emision, long cursoId,
                                      YearMonth periodo) {
        return new InvoiceDto(id, emision, emision.withDayOfMonth(1), periodo, "concepto", CUOTA, LUNES_Y_MIERCOLES,
                clienteId, cursoId, reciboId, null);
    }

    private static Course curso(long id, String nombre, LocalDate inicio, LocalDate fin) {
        return new Course(id, nombre, new CourseSchedule(inicio, fin, LocalTime.of(17, 0), 60, LUNES_Y_MIERCOLES),
                10, 1L, 2L);
    }

    @Test
    void searchPorMesDevuelveLosRecibosDelMes() {
        InvoiceDto octubre = factura(1L, CLIENTE_ID, 20L, LocalDate.of(2026, 10, 5), NATACION_ID, YearMonth.of(2026, 10));
        when(invoiceDao.findByIssueMonth(YearMonth.of(2026, 10))).thenReturn(List.of(octubre));
        when(receiptDao.findByIds(Set.of(20L)))
                .thenReturn(List.of(new Receipt(20L, CLIENTE_ID, null, ReceiptStatus.GENERATED, null, null, 0, null)));

        List<ReceiptDto> recibos = servicio(LocalDate.of(2026, 10, 25)).search(YearMonth.of(2026, 10), null);

        assertEquals(List.of(20L), recibos.stream().map(ReceiptDto::id).toList());
    }

    @Test
    void searchPorClienteYMesFiltraSusRecibosPorElMesDeEmision() {
        InvoiceDto septiembre = factura(1L, CLIENTE_ID, 20L, LocalDate.of(2026, 9, 30), NATACION_ID, YearMonth.of(2026, 9));
        InvoiceDto octubre = factura(2L, CLIENTE_ID, 21L, LocalDate.of(2026, 10, 1), NATACION_ID, YearMonth.of(2026, 10));
        when(invoiceDao.findByClient(CLIENTE_ID)).thenReturn(List.of(septiembre, octubre));
        when(receiptDao.findByIds(Set.of(20L, 21L))).thenReturn(List.of(
                new Receipt(20L, CLIENTE_ID, null, ReceiptStatus.GENERATED, null, null, 0, null),
                new Receipt(21L, CLIENTE_ID, null, ReceiptStatus.GENERATED, null, null, 0, null)));

        InvoiceServiceImpl servicio = servicio(LocalDate.of(2026, 10, 25));

        assertEquals(List.of(21L), servicio.search(YearMonth.of(2026, 10), CLIENTE_ID).stream()
                .map(ReceiptDto::id).toList());
        assertEquals(List.of(20L, 21L), servicio.search(null, CLIENTE_ID).stream()
                .map(ReceiptDto::id).toList());
    }

    @Test
    void searchSinFiltrosNoBusca() {
        assertTrue(servicio(LocalDate.of(2026, 10, 25)).search(null, null).isEmpty());
        verifyNoInteractions(invoiceDao);
    }

    @Test
    void listByStatusDevuelveLosRecibosDeEseEstado() {
        InvoiceDto linea = factura(1L, CLIENTE_ID, 21L, LocalDate.of(2026, 10, 5), NATACION_ID, YearMonth.of(2026, 10));
        when(receiptDao.findIdsByStatus(ReceiptStatus.GENERATED)).thenReturn(List.of(21L));
        when(invoiceDao.findByReceipts(List.of(21L))).thenReturn(List.of(linea));
        when(receiptDao.findByIds(Set.of(21L)))
                .thenReturn(List.of(new Receipt(21L, CLIENTE_ID, null, ReceiptStatus.GENERATED, null, null, 0, null)));

        List<ReceiptDto> pendientes = servicio(LocalDate.of(2026, 10, 25)).listByStatus(ReceiptStatus.GENERATED);

        assertEquals(List.of(new ReceiptDto(21L, CLIENTE_ID, LocalDate.of(2026, 10, 5), LocalDate.of(2026, 10, 1),
                null, ReceiptStatus.GENERATED, null, null, 0, null, List.of(linea))), pendientes);
    }

    @Test
    void listNotGeneratedCalculaElReciboDeLosClientesActivosConCuotasSinGuardarNada() {
        long sinCuotas = 11L;
        long inactivo = 12L;
        when(clientDao.findAll()).thenReturn(List.of(new UserDto(CLIENTE_ID, "Carla", "Soto Mora", true),
                new UserDto(sinCuotas, "Dario", "Lara", true), new UserDto(inactivo, "Elisa", "Rey", false)));
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 9, 11), SubscriptionStatus.ACTIVE));
        when(subscriptionDao.findCurrentByClient(sinCuotas)).thenReturn(List.of());
        when(courseDao.findByIds(List.of(NATACION_ID))).thenReturn(List.of(NATACION));
        when(courseDao.findByIds(List.of())).thenReturn(List.of());
        yaCobrado();
        when(invoiceDao.findByClient(sinCuotas)).thenReturn(List.of());

        List<NotGeneratedReceiptDto> recibos = servicio(LocalDate.of(2026, 10, 5)).listNotGenerated();

        assertEquals(1, recibos.size());
        NotGeneratedReceiptDto recibo = recibos.get(0);
        assertEquals(CLIENTE_ID, recibo.clientId());
        assertEquals(ReceiptStatus.NOT_GENERATED, recibo.status());
        assertEquals(LocalDate.of(2026, 10, 5), recibo.issueDate());
        assertEquals(LocalDate.of(2026, 10, 1), recibo.valueDate());
        assertEquals(List.of("Cuota retroactiva: Natacion - septiembre 2026", "Natacion - octubre 2026"),
                recibo.lines().stream().map(NewInvoiceDto::concept).toList());
        assertEquals(new BigDecimal("60.00"), recibo.total());
        verify(receiptDao, never()).insert(anyLong());
        verify(invoiceDao, never()).insert(anyLong(), any());
    }

    @Test
    void searchNotGeneratedFiltraPorMesDeEmisionYCliente() {
        when(clientDao.findAll()).thenReturn(List.of(new UserDto(CLIENTE_ID, "Carla", "Soto Mora", true)));
        inscrito(inscripcion(NATACION_ID, LocalDate.of(2026, 10, 1), SubscriptionStatus.ACTIVE));
        when(courseDao.findByIds(List.of(NATACION_ID))).thenReturn(List.of(NATACION));
        yaCobrado();
        InvoiceServiceImpl servicio = servicio(LocalDate.of(2026, 10, 5));

        assertEquals(1, servicio.searchNotGenerated(YearMonth.of(2026, 10), null).size());
        assertEquals(1, servicio.searchNotGenerated(null, CLIENTE_ID).size());
        assertEquals(1, servicio.searchNotGenerated(YearMonth.of(2026, 10), CLIENTE_ID).size());
        assertTrue(servicio.searchNotGenerated(YearMonth.of(2026, 9), null).isEmpty());
        assertTrue(servicio.searchNotGenerated(null, 99L).isEmpty());
    }

    @Test
    void searchNotGeneratedSinFiltrosNoBusca() {
        assertTrue(servicio(LocalDate.of(2026, 10, 5)).searchNotGenerated(null, null).isEmpty());
        verifyNoInteractions(clientDao);
    }

    @Test
    void listActiveClientsDescartaLosInactivos() {
        UserDto activo = new UserDto(CLIENTE_ID, "Carla", "Soto Mora", true);
        when(clientDao.findAll()).thenReturn(List.of(activo, new UserDto(11L, "Dario", "Lara", false)));

        assertEquals(List.of(activo), servicio(LocalDate.of(2026, 10, 5)).listActiveClients());
    }

    @Test
    void listClientsDevuelveTodosLosClientes() {
        List<UserDto> clientes = List.of(new UserDto(CLIENTE_ID, "Carla", "Soto Mora", true));
        when(clientDao.findAll()).thenReturn(clientes);

        assertEquals(clientes, servicio(LocalDate.of(2026, 10, 25)).listClients());
    }

    @Test
    void listClientsMuestraConElNombreConservadoALosSociosDadosDeBaja() {
        UserDto activo = new UserDto(CLIENTE_ID, "Carla", "Soto Mora", true);
        when(clientDao.findAll()).thenReturn(List.of(activo, new UserDto(11L, "Socio", "dado de baja", false)));
        when(receiptDao.findPayers(List.of(11L))).thenReturn(Map.of(11L, new PayerDto("Dario Lara", "44444444A")));

        assertEquals(List.of(activo, new UserDto(11L, "Dario Lara", "", false)),
                servicio(LocalDate.of(2026, 10, 25)).listClients());
    }
}
