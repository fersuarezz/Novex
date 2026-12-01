package giis.ips.repository.invoice;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;
import giis.ips.service.invoice.InvoiceDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcInvoiceDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/invoices-test-data.sql"})
class JdbcInvoiceDaoTest {

    private static final long BRUNO = 2L;
    private static final long CARLA = 3L;
    private static final long NATACION = 1L;

    @Autowired
    private InvoiceDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void findByClientDevuelveSusFacturasPorFechaDeEmision() {
        assertEquals(List.of(1L, 3L, 2L), ids(dao.findByClient(BRUNO)));
    }

    @Test
    void findByClientConvierteLasColumnas() {
        InvoiceDto factura = dao.findByClient(CARLA).get(0);

        assertEquals(4L, factura.id());
        assertEquals(LocalDate.of(2026, 10, 31), factura.issueDate());
        assertEquals(LocalDate.of(2026, 10, 1), factura.valueDate());
        assertEquals(YearMonth.of(2026, 10), factura.period());
        assertEquals("Natacion octubre", factura.concept());
        assertEquals(new BigDecimal("25.50"), factura.amount());
        assertEquals(Set.of(DayOfWeek.MONDAY), factura.activeDays());
        assertEquals(CARLA, factura.clientId());
        assertEquals(NATACION, factura.eventId());
        assertEquals(4L, factura.receiptId());
        assertNull(factura.rejectedIntakeId());
    }

    @Test
    void noSePuedeCobrarDosVecesElMismoMesDeUnEvento() {
        assertThrows(DuplicateKeyException.class, () -> dao.insert(4L, new NewInvoiceDto(LocalDate.of(2026, 11, 3),
                LocalDate.of(2026, 11, 1), YearMonth.of(2026, 10), "Natacion octubre", new BigDecimal("30.00"),
                Set.of(DayOfWeek.MONDAY), CARLA, NATACION)));
    }

    @Test
    void findByClientDevuelveVacioSiNoTieneFacturas() {
        assertTrue(dao.findByClient(99L).isEmpty());
    }

    @Test
    void findByIssueMonthIncluyeElPrimerYElUltimoDiaDelMes() {
        assertEquals(List.of(3L, 4L), ids(dao.findByIssueMonth(YearMonth.of(2026, 10))));
    }

    @Test
    void findByIssueMonthDevuelveVacioSiNoHayFacturasEseMes() {
        assertTrue(dao.findByIssueMonth(YearMonth.of(2025, 10)).isEmpty());
    }

    @Test
    void insertGuardaLaFacturaEnSuReciboSinDevolucion() {
        long id = dao.insert(4L, new NewInvoiceDto(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1),
                YearMonth.of(2026, 11), "Natacion noviembre", new BigDecimal("30.00"),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), CARLA, NATACION));

        InvoiceDto factura = dao.findByClient(CARLA).get(1);
        assertEquals(new InvoiceDto(id, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1), YearMonth.of(2026, 11),
                "Natacion noviembre", new BigDecimal("30.00"), Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                CARLA, NATACION, 4L, null), factura);
    }

    @Test
    void findByReceiptsDevuelveLasFacturasDeEsosRecibos() {
        assertEquals(List.of(3L, 4L, 2L), ids(dao.findByReceipts(List.of(2L, 3L, 4L))));
    }

    @Test
    void findByReceiptsSinIdentificadoresDevuelveVacio() {
        assertTrue(dao.findByReceipts(List.of()).isEmpty());
    }

    @Test
    void markRejectedApuntaLasFacturasDeLosRecibosALaRespuestaDelBanco() {
        jdbc.update("INSERT INTO intake (id, date, bank, receipt_batch_id, file_name, file_content)"
                + " VALUES (5, '2026-09-20', '2100', 1, 'respuesta.json', '{}')");

        assertEquals(1, dao.markRejected(List.of(1L), 5L));

        assertEquals(5L, dao.findByReceipts(List.of(1L)).get(0).rejectedIntakeId());
        assertNull(dao.findByReceipts(List.of(2L)).get(0).rejectedIntakeId());
    }

    @Test
    void copyToReceiptCopiaLasFacturasConLaNuevaEmisionYLaMismaFechaDeValor() {
        reemision(5L, 1L);

        assertEquals(1, dao.copyToReceipt(1L, 5L, LocalDate.of(2026, 11, 17)));

        InvoiceDto copia = dao.findByReceipts(List.of(5L)).get(0);
        assertEquals(new InvoiceDto(copia.id(), LocalDate.of(2026, 11, 17), LocalDate.of(2026, 9, 1),
                YearMonth.of(2026, 9), "Natacion septiembre", new BigDecimal("30.00"),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), BRUNO, NATACION, 5L, null), copia);
        assertEquals(List.of(1L), ids(dao.findByReceipts(List.of(1L))));
    }

    @Test
    void copyToReceiptNoCopiaDosVecesLasCuotasDeUnRecibo() {
        reemision(5L, 1L);
        dao.copyToReceipt(1L, 5L, LocalDate.of(2026, 11, 17));
        reemision(6L, 2L);

        assertThrows(DuplicateKeyException.class, () -> dao.copyToReceipt(1L, 6L, LocalDate.of(2026, 11, 18)));
    }

    @Test
    void laCopiaDeUnaCopiaEsOtroCobroDeLaCuota() {
        reemision(5L, 1L);
        dao.copyToReceipt(1L, 5L, LocalDate.of(2026, 11, 17));
        reemision(6L, 5L);

        assertEquals(1, dao.copyToReceipt(5L, 6L, LocalDate.of(2026, 12, 1)));
        assertEquals(3, dao.findByClient(BRUNO).stream()
                .filter(factura -> factura.period().equals(YearMonth.of(2026, 9))).count());
    }

    @Test
    void copyToReceiptDeUnReciboSinFacturasNoCopiaNada() {
        reemision(5L, 1L);

        assertEquals(0, dao.copyToReceipt(99L, 5L, LocalDate.of(2026, 11, 17)));
    }

    private void reemision(long id, long reissueOfId) {
        jdbc.update("INSERT INTO receipt (id, client_id, status, reissue_of_id, surcharge) VALUES (?, ?, 'GENERATED', ?,"
                + " 1.50)", id, BRUNO, reissueOfId);
    }

    @Test
    void markRejectedSinRecibosNoHaceNada() {
        assertEquals(0, dao.markRejected(List.of(), 5L));
    }

    private static List<Long> ids(List<InvoiceDto> invoices) {
        return invoices.stream().map(InvoiceDto::id).toList();
    }
}
