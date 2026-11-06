package giis.ips.service.invoice;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptBatchDto;
import giis.ips.domain.model.invoice.ReceiptBatchExport;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.invoice.SepaDocument;
import giis.ips.domain.model.invoice.SepaMandate;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    @InjectMocks
    private ReceiptBatchServiceImpl service;

    @Test
    void createBatchCreaElLoteDeLaEntidadYGeneraUnaOrdenSepaPorRecibo() throws ApplicationException {
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null),
                new Receipt(21L, DARIO, null, ReceiptStatus.GENERATED, null));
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
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null),
                new Receipt(22L, ELISA, null, ReceiptStatus.GENERATED, null));

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.createBatch(List.of(20L, 22L)));

        assertEquals("receipt.differentBanks", error.getKey());
        assertArrayEquals(new Object[]{"0049, 2100"}, error.getArgs());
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
                .thenReturn(List.of(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null)));

        assertThrows(NotFoundException.class, () -> service.createBatch(List.of(20L, 99L)));
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchSoloAdmiteRecibosGeneradosSinLote() {
        for (Receipt otro : List.of(
                new Receipt(21L, DARIO, 1L, ReceiptStatus.ISSUED, null),
                new Receipt(21L, DARIO, 1L, ReceiptStatus.COLLECTED, null),
                new Receipt(21L, DARIO, 1L, ReceiptStatus.RETURNED, "Sin fondos"))) {
            when(receiptDao.findByIds(Set.of(20L, 21L)))
                    .thenReturn(List.of(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null), otro));

            ValidationException error = assertThrows(ValidationException.class,
                    () -> service.createBatch(List.of(20L, 21L)));
            assertEquals("receipt.alreadyInBatch", error.getKey());
        }
        verify(receiptDao, never()).insertBatch(anyString());
    }

    @Test
    void createBatchFallaSiOtroLoteSeAdelanta() {
        pendientes(new Receipt(20L, CARLA, null, ReceiptStatus.GENERATED, null),
                new Receipt(21L, DARIO, null, ReceiptStatus.GENERATED, null));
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

        assertEquals(List.of(new ReceiptBatchDto(lote(), List.of(carla))), service.listBatches());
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
                null, lineas);
    }
}
