package giis.ips.service.invoice;

import giis.ips.service.audit.AuditLog;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.BankResponseResult;
import giis.ips.domain.model.invoice.Intake;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptBatchDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import giis.ips.domain.model.invoice.SepaDocument;
import giis.ips.domain.model.invoice.SepaMandate;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.user.UserDao;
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
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReceiptBatchServiceImplTest {

    private static final long CARLA = 4L;
    private static final long DARIO = 5L;
    private static final long ELISA = 6L;
    private static final long LOTE_ID = 3L;

    // Carla y Darío son de la entidad 2100; Elisa, de la 0049
    private static final Map<Long, String> IBANS = Map.of(
            CARLA, "ES9121000418450200051332",
            DARIO, "ES79 2100 0813 6101 2345 6789",
            ELISA, "ES6600490418401234567891");

    private static final LocalDate EMISION = LocalDate.of(2026, 10, 5);
    private static final LocalDate HOY = LocalDate.of(2026, 11, 7);
    private static final Clock RELOJ = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    private static final String FICHERO = "respuesta.json";
    private static final byte[] CONTENIDO = "{}".getBytes();
    private static final long INTAKE_ID = 9L;

    @Mock
    private AuditLog auditLog;

    @Mock
    private ReceiptDao receiptDao;
    @Mock
    private InvoiceService invoiceService;
    @Mock
    private ClientDao clientDao;
    @Mock
    private UserDao userDao;
    @Mock
    private SepaMandateRenderer renderer;
    @Mock
    private InvoiceDao invoiceDao;
    @Mock
    private BankResponseReader responseReader;

    private ReceiptBatchServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReceiptBatchServiceImpl(receiptDao, invoiceDao, invoiceService, clientDao, userDao, renderer,
                responseReader, RELOJ, auditLog);
    }

    @Test
    void createBatchCreaElLoteDeLaEntidadYGeneraUnaOrdenSepaPorRecibo() throws ApplicationException {
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null, null, 0, null),
                new Receipt(21L, DARIO, null, ReceiptStatus.GENERATED, null, null, 0, null));
        when(receiptDao.insertBatch("2100")).thenReturn(LOTE_ID);
        when(receiptDao.assignBatch(Set.of(20L, 21L), LOTE_ID)).thenReturn(2);
        when(invoiceService.listByIds(Set.of(20L, 21L)))
                .thenReturn(List.of(recibo(20L, CARLA, "30.00", "1000.00"), recibo(21L, DARIO, "30.00")));
        when(userDao.getByIds(Set.of(CARLA, DARIO))).thenReturn(List.of(
                new UserDto(CARLA, "Carla", "Soto Mora", true), new UserDto(DARIO, "Dario", "Lara", true)));
        when(renderer.render(any())).thenAnswer(invocation -> {
            SepaMandate orden = invocation.getArgument(0);
            return ("pdf " + orden.receipt().id()).getBytes();
        });

        ReceiptBatchExport exportacion = service.createBatch(List.of(20L, 21L, 20L));

        assertEquals(LOTE_ID, exportacion.batchId());
        assertEquals(List.of("lote-3-recibo-20.pdf", "lote-3-recibo-21.pdf"),
                exportacion.documents().stream().map(SepaDocument::fileName).toList());
        assertEquals("pdf 21", new String(exportacion.documents().get(1).content()));

        ArgumentCaptor<SepaMandate> ordenes = ArgumentCaptor.forClass(SepaMandate.class);
        verify(renderer, times(2)).render(ordenes.capture());
        SepaMandate primera = ordenes.getAllValues().get(0);
        assertEquals(LOTE_ID, primera.batchId());
        assertEquals("Carla Soto Mora", primera.debtorName());
        assertEquals(IBANS.get(CARLA), primera.iban());
        assertEquals(new BigDecimal("1030.00"), primera.receipt().total());
    }

    @Test
    void createBatchNoAdmiteRecibosDeClientesDeDistintosBancos() {
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null, null, 0, null),
                new Receipt(22L, ELISA, null, ReceiptStatus.GENERATED, null, null, 0, null));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createBatch(List.of(20L, 22L)));

        assertEquals("receipt.differentBanks", error.getKey());
        assertArrayEquals(new Object[]{"0049, 2100"}, error.getArgs());
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchConLosReclamadosGeneraSuReemisionYLaIncluyeAunqueSeaDeOtraEntidad() throws ApplicationException {
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null, null, 0, null));
        when(receiptDao.findReclaimedWithoutReissue())
                .thenReturn(List.of(new Receipt(17L, ELISA, 1L, ReceiptStatus.RECLAIMED, "Sin fondos", null, 0, null)));
        when(invoiceService.generateReissue(17L)).thenReturn(recibo(30L, ELISA, "30.00"));
        when(clientDao.getIbans(Set.of(ELISA))).thenReturn(Map.of(ELISA, IBANS.get(ELISA)));
        when(receiptDao.insertBatch("2100")).thenReturn(LOTE_ID);
        when(receiptDao.assignBatch(Set.of(20L, 30L), LOTE_ID)).thenReturn(2);
        when(invoiceService.listByIds(Set.of(20L, 30L)))
                .thenReturn(List.of(recibo(20L, CARLA, "30.00"), recibo(30L, ELISA, "30.00")));
        when(userDao.getByIds(Set.of(CARLA, ELISA))).thenReturn(List.of(
                new UserDto(CARLA, "Carla", "Soto Mora", true), new UserDto(ELISA, "Elisa", "Gil", true)));
        when(clientDao.getIbans(Set.of(CARLA, ELISA))).thenReturn(Map.of(CARLA, IBANS.get(CARLA),
                ELISA, IBANS.get(ELISA)));
        when(renderer.render(any())).thenReturn("pdf".getBytes());

        ReceiptBatchExport exportacion = service.createBatch(List.of(20L), true);

        assertEquals(List.of("lote-3-recibo-20.pdf", "lote-3-recibo-30.pdf"),
                exportacion.documents().stream().map(SepaDocument::fileName).toList());
        ArgumentCaptor<SepaMandate> ordenes = ArgumentCaptor.forClass(SepaMandate.class);
        verify(renderer, times(2)).render(ordenes.capture());
        SepaMandate reemision = ordenes.getAllValues().get(1);
        assertEquals("Elisa Gil", reemision.debtorName());
        assertEquals(IBANS.get(ELISA), reemision.iban());
        verify(receiptDao).insertBatch("2100");
    }

    @Test
    void createBatchSoloConLosReclamadosUsaLaEntidadDeSusReemisiones() throws ApplicationException {
        when(receiptDao.findReclaimedWithoutReissue())
                .thenReturn(List.of(new Receipt(17L, ELISA, 1L, ReceiptStatus.RECLAIMED, "Sin fondos", null, 0, null)));
        when(invoiceService.generateReissue(17L)).thenReturn(recibo(30L, ELISA, "30.00"));
        when(clientDao.getIbans(Set.of(ELISA))).thenReturn(Map.of(ELISA, IBANS.get(ELISA)));
        when(receiptDao.insertBatch("0049")).thenReturn(LOTE_ID);
        when(receiptDao.assignBatch(Set.of(30L), LOTE_ID)).thenReturn(1);
        when(invoiceService.listByIds(Set.of(30L))).thenReturn(List.of(recibo(30L, ELISA, "30.00")));
        when(userDao.getByIds(Set.of(ELISA)))
                .thenReturn(List.of(new UserDto(ELISA, "Elisa", "Gil", true)));
        when(renderer.render(any())).thenReturn("pdf".getBytes());

        ReceiptBatchExport exportacion = service.createBatch(List.of(), true);

        assertEquals(1, exportacion.documents().size());
        verify(receiptDao).insertBatch("0049");
    }

    @Test
    void createBatchConLaCasillaDeReclamadosPeroSinNingunoNiRecibosFalla() throws ApplicationException {
        when(receiptDao.findReclaimedWithoutReissue()).thenReturn(List.of());

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createBatch(List.of(), true));

        assertEquals("receipt.noneSelected", error.getKey());
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchSinRecibosFalla() {
        assertThrows(ValidationException.class, () -> service.createBatch(List.of()));
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchFallaSiAlgunReciboNoExiste() {
        when(receiptDao.findByIds(Set.of(20L, 99L)))
                .thenReturn(List.of(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null, null, 0, null)));

        assertThrows(NotFoundException.class, () -> service.createBatch(List.of(20L, 99L)));
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchSoloAdmiteRecibosGeneradosSinLote() {
        for (Receipt otro : List.of(
                new Receipt(21L, DARIO, 1L, ReceiptStatus.ISSUED, null, null, 0, null),
                new Receipt(21L, DARIO, 1L, ReceiptStatus.COLLECTED, null, null, 0, null),
                new Receipt(21L, DARIO, 1L, ReceiptStatus.RETURNED, "Sin fondos", null, 0, null))) {
            when(receiptDao.findByIds(Set.of(20L, 21L)))
                    .thenReturn(List.of(
                            new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null, null, 0, null), otro));

            ValidationException error = assertThrows(ValidationException.class,
                    () -> service.createBatch(List.of(20L, 21L)));
            assertEquals("receipt.alreadyInBatch", error.getKey());
        }
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchFallaSiOtroLoteSeAdelanta() {
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null, null, 0, null),
                new Receipt(21L, DARIO, null, ReceiptStatus.GENERATED, null, null, 0, null));
        when(receiptDao.insertBatch("2100")).thenReturn(LOTE_ID);
        when(receiptDao.assignBatch(Set.of(20L, 21L), LOTE_ID)).thenReturn(1);

        assertThrows(ValidationException.class, () -> service.createBatch(List.of(20L, 21L)));
        verify(renderer, never()).render(any());
    }

    @Test
    void listBatchesDevuelveCadaLoteConSusRecibos() {
        ReceiptDto carla = recibo(20L, CARLA, "30.00");
        when(receiptDao.findBatches()).thenReturn(List.of(lote()));
        when(receiptDao.findIdsByBatch(LOTE_ID)).thenReturn(List.of(20L));
        when(invoiceService.listByIds(List.of(20L))).thenReturn(List.of(carla));
        when(receiptDao.findIntakeByBatch(LOTE_ID)).thenReturn(Optional.empty());

        assertEquals(List.of(new ReceiptBatchDto(lote(), List.of(carla), null)), service.listBatches());
    }

    @Test
    void listBatchesIncluyeLaRespuestaDelBanco() {
        Intake respuesta = new Intake(INTAKE_ID, LOTE_ID, HOY, FICHERO);
        when(receiptDao.findBatches()).thenReturn(List.of(lote()));
        when(receiptDao.findIdsByBatch(LOTE_ID)).thenReturn(List.of());
        when(invoiceService.listByIds(List.of())).thenReturn(List.of());
        when(receiptDao.findIntakeByBatch(LOTE_ID)).thenReturn(Optional.of(respuesta));

        assertEquals(respuesta, service.listBatches().get(0).intake());
    }

    // --- Respuesta del banco ---

    @Test
    void registerResponseDevuelveLosRecibosDelFicheroYCobraElResto() throws ApplicationException {
        respuesta(new ReturnedReceipt(21L, "Sin fondos"), new ReturnedReceipt(20L, "Cuenta cancelada"));
        loteSinRespuesta(20L, 21L, 22L);
        when(receiptDao.insertIntake(eq(LOTE_ID), eq("2100"), eq(HOY), any())).thenReturn(INTAKE_ID);
        when(receiptDao.returnReceipt(anyLong(), anyLong(), anyString())).thenReturn(true);
        when(receiptDao.collectIssued(LOTE_ID)).thenReturn(1);

        BankResponseResult resultado = service.registerResponse(FICHERO, CONTENIDO);

        assertEquals(new BankResponseResult(LOTE_ID, 1, 2), resultado);
        verify(receiptDao).returnReceipt(21L, LOTE_ID, "Sin fondos");
        verify(receiptDao).returnReceipt(20L, LOTE_ID, "Cuenta cancelada");
        verify(invoiceDao).markRejected(Set.of(20L, 21L), INTAKE_ID);
        verify(receiptDao).collectIssued(LOTE_ID);
    }

    @Test
    void registerResponseGuardaElFicheroConLaFechaDeHoy() throws ApplicationException {
        respuesta();
        loteSinRespuesta(20L);
        when(receiptDao.collectIssued(LOTE_ID)).thenReturn(1);

        assertEquals(new BankResponseResult(LOTE_ID, 1, 0), service.registerResponse(FICHERO, CONTENIDO));

        ArgumentCaptor<IntakeFile> fichero = ArgumentCaptor.forClass(IntakeFile.class);
        verify(receiptDao).insertIntake(eq(LOTE_ID), eq("2100"), eq(HOY), fichero.capture());
        assertEquals(FICHERO, fichero.getValue().fileName());
        assertArrayEquals(CONTENIDO, fichero.getValue().content());
        verify(receiptDao, never()).returnReceipt(anyLong(), anyLong(), anyString());
    }

    @Test
    void registerResponseFallaSiElLoteNoExiste() throws ApplicationException {
        respuesta();
        when(receiptDao.findBatch(LOTE_ID)).thenReturn(Optional.empty());

        NotFoundException error = assertThrows(NotFoundException.class,
                () -> service.registerResponse(FICHERO, CONTENIDO));

        assertEquals("receipt.batch.notFound", error.getKey());
        verify(receiptDao, never()).insertIntake(anyLong(), anyString(), any(), any());
    }

    @Test
    void registerResponseFallaSiElLoteYaTieneRespuesta() throws ApplicationException {
        respuesta();
        when(receiptDao.findBatch(LOTE_ID)).thenReturn(Optional.of(lote()));
        when(receiptDao.findIntakeByBatch(LOTE_ID))
                .thenReturn(Optional.of(new Intake(INTAKE_ID, LOTE_ID, HOY, FICHERO)));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.registerResponse(FICHERO, CONTENIDO));

        assertEquals("receipt.response.alreadyRegistered", error.getKey());
        verify(receiptDao, never()).insertIntake(anyLong(), anyString(), any(), any());
    }

    @Test
    void registerResponseFallaSiAlgunReciboNoEsDelLote() throws ApplicationException {
        respuesta(new ReturnedReceipt(99L, "Sin fondos"), new ReturnedReceipt(20L, "Sin fondos"),
                new ReturnedReceipt(98L, "Sin fondos"));
        loteSinRespuesta(20L, 21L);

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.registerResponse(FICHERO, CONTENIDO));

        assertEquals("receipt.response.notInBatch", error.getKey());
        assertArrayEquals(new Object[]{"98, 99", LOTE_ID}, error.getArgs());
        verify(receiptDao, never()).insertIntake(anyLong(), anyString(), any(), any());
    }

    @Test
    void registerResponseFallaSiOtraRespuestaSeAdelanta() throws ApplicationException {
        respuesta(new ReturnedReceipt(20L, "Sin fondos"));
        loteSinRespuesta(20L, 21L);
        when(receiptDao.returnReceipt(20L, LOTE_ID, "Sin fondos")).thenReturn(false);

        assertThrows(ValidationException.class, () -> service.registerResponse(FICHERO, CONTENIDO));
        verify(receiptDao, never()).collectIssued(anyLong());
    }

    @Test
    void registerResponseNoAdmiteNombresDeFicheroDemasiadoLargos() throws ApplicationException {
        String largo = "r".repeat(ReceiptBatchServiceImpl.MAX_FILE_NAME_LENGTH) + ".json";
        when(responseReader.read(largo, CONTENIDO)).thenReturn(new BankResponse(LOTE_ID, List.of()));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.registerResponse(largo, CONTENIDO));

        assertEquals("receipt.response.fileNameTooLong", error.getKey());
        verify(receiptDao, never()).findBatch(anyLong());
    }

    @Test
    void registerResponseNoTocaNadaSiElFicheroNoEsValido() throws ApplicationException {
        when(responseReader.read(FICHERO, CONTENIDO)).thenThrow(new ValidationException("receipt.response.malformed"));

        assertThrows(ValidationException.class, () -> service.registerResponse(FICHERO, CONTENIDO));
        verify(receiptDao, never()).findBatch(anyLong());
    }

    @Test
    void getResponseFileDevuelveElFicheroGuardado() throws NotFoundException {
        IntakeFile fichero = new IntakeFile(FICHERO, CONTENIDO);
        when(receiptDao.findIntakeFile(LOTE_ID)).thenReturn(Optional.of(fichero));

        assertEquals(fichero, service.getResponseFile(LOTE_ID));
    }

    @Test
    void getResponseFileFallaSiElBancoNoHaRespondido() {
        when(receiptDao.findIntakeFile(LOTE_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getResponseFile(LOTE_ID));
    }

    @Test
    void responseFormatsSonLosDelLector() {
        when(responseReader.supportedExtensions()).thenReturn(new TreeSet<>(Set.of("csv", "json", "xml")));

        assertEquals(Set.of("csv", "json", "xml"), service.responseFormats());
    }

    private void respuesta(ReturnedReceipt... devueltos) throws ValidationException {
        when(responseReader.read(FICHERO, CONTENIDO)).thenReturn(new BankResponse(LOTE_ID, List.of(devueltos)));
    }

    private void loteSinRespuesta(Long... recibos) {
        when(receiptDao.findBatch(LOTE_ID)).thenReturn(Optional.of(lote()));
        when(receiptDao.findIntakeByBatch(LOTE_ID)).thenReturn(Optional.empty());
        when(receiptDao.findIdsByBatch(LOTE_ID)).thenReturn(List.of(recibos));
    }

    @Test
    void bankCodesDevuelveLaEntidadDeCadaCliente() {
        when(clientDao.getIbans(List.of(CARLA, ELISA)))
                .thenReturn(Map.of(CARLA, IBANS.get(CARLA), ELISA, IBANS.get(ELISA)));

        assertEquals(Map.of(CARLA, "2100", ELISA, "0049"), service.bankCodes(List.of(CARLA, ELISA)));
    }

    private void pendientes(Receipt... recibos) {
        Set<Long> ids = new LinkedHashSet<>();
        Set<Long> clientes = new HashSet<>();
        Map<Long, String> ibans = new HashMap<>();
        for (Receipt recibo : recibos) {
            ids.add(recibo.id());
            clientes.add(recibo.clientId());
            ibans.put(recibo.clientId(), IBANS.get(recibo.clientId()));
        }
        when(receiptDao.findByIds(ids)).thenReturn(List.of(recibos));
        when(clientDao.getIbans(clientes)).thenReturn(ibans);
    }

    private static ReceiptBatch lote() {
        return new ReceiptBatch(LOTE_ID, "2100", LocalDateTime.of(2026, 10, 5, 10, 0));
    }

    private static ReceiptDto recibo(long id, long cliente, String... importes) {
        List<InvoiceDto> lineas = Arrays.stream(importes)
                .map(importe -> new InvoiceDto(id * 10, EMISION, EMISION.withDayOfMonth(1), YearMonth.from(EMISION),
                        "Natacion", new BigDecimal(importe), Set.of(DayOfWeek.MONDAY), cliente, 1L, id, null))
                .toList();
        return new ReceiptDto(id, cliente, EMISION, EMISION.withDayOfMonth(1), LOTE_ID, ReceiptStatus.ISSUED,
                null, null, 0, null, lineas);
    }
}
