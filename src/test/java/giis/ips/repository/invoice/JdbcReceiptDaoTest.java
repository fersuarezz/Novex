package giis.ips.repository.invoice;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.service.invoice.ReceiptDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcReceiptDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/invoices-test-data.sql"})
class JdbcReceiptDaoTest {

    private static final long BRUNO = 2L;
    private static final long CARLA = 3L;
    private static final long LOTE_SEPTIEMBRE = 1L;

    @Autowired
    private ReceiptDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void insertCreaElReciboGeneradoYSinLote() {
        long id = dao.insert(CARLA);

        assertEquals(List.of(new Receipt(id, CARLA, null, ReceiptStatus.GENERATED, null)),
                dao.findByIds(List.of(id)));
    }

    @Test
    void findByIdsDevuelveLosRecibosConSuLoteYEstado() {
        assertEquals(List.of(
                        new Receipt(1L, BRUNO, LOTE_SEPTIEMBRE, ReceiptStatus.ISSUED, null),
                        new Receipt(4L, CARLA, null, ReceiptStatus.GENERATED, null)),
                dao.findByIds(List.of(4L, 1L, 99L)));
    }

    @Test
    void findByIdsDevuelveElMotivoDeLosDevueltos() {
        jdbc.update("UPDATE receipt SET status = 'RETURNED', return_reason = 'Cuenta cancelada' WHERE id = 1");

        assertEquals(new Receipt(1L, BRUNO, LOTE_SEPTIEMBRE, ReceiptStatus.RETURNED, "Cuenta cancelada"),
                dao.findByIds(List.of(1L)).get(0));
    }

    @Test
    void unReciboDevueltoNecesitaMotivo() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE receipt SET status = 'RETURNED' WHERE id = 1"));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE receipt SET return_reason = 'Sin fondos' WHERE id = 1"));
    }

    @Test
    void findByIdsSinIdentificadoresDevuelveVacio() {
        assertTrue(dao.findByIds(List.of()).isEmpty());
    }

    @Test
    void findIdsByStatusDevuelveLosRecibosDeEseEstado() {
        assertEquals(List.of(2L, 3L, 4L), dao.findIdsByStatus(ReceiptStatus.GENERATED));
        assertEquals(List.of(1L), dao.findIdsByStatus(ReceiptStatus.ISSUED));
        assertTrue(dao.findIdsByStatus(ReceiptStatus.COLLECTED).isEmpty());
    }

    @Test
    void insertBatchCreaUnLoteDeLaEntidad() {
        long lote = dao.insertBatch("2100");

        ReceiptBatch creado = dao.findBatches().get(0);
        assertEquals(lote, creado.id());
        assertEquals("2100", creado.bankCode());
        assertNotNull(creado.createdAt());
    }

    @Test
    void findBatchesDevuelveLosLotesDelMasRecienteAlMasAntiguo() {
        long lote = dao.insertBatch("2100");

        List<ReceiptBatch> lotes = dao.findBatches();

        assertEquals(List.of(lote, LOTE_SEPTIEMBRE), lotes.stream().map(ReceiptBatch::id).toList());
        assertEquals(new ReceiptBatch(LOTE_SEPTIEMBRE, "2100", LocalDateTime.of(2026, 9, 2, 9, 0)), lotes.get(1));
    }

    @Test
    void assignBatchAsignaElLoteYEmiteLosRecibosGenerados() {
        long lote = dao.insertBatch("2100");

        assertEquals(2, dao.assignBatch(List.of(2L, 4L), lote));

        assertEquals(List.of(new Receipt(2L, BRUNO, lote, ReceiptStatus.ISSUED, null),
                new Receipt(4L, CARLA, lote, ReceiptStatus.ISSUED, null)), dao.findByIds(List.of(2L, 4L)));
        assertEquals(List.of(2L, 4L), dao.findIdsByBatch(lote));
        assertEquals(List.of(3L), dao.findIdsByStatus(ReceiptStatus.GENERATED));
    }

    @Test
    void assignBatchNoCambiaLosRecibosQueYaTienenLote() {
        long lote = dao.insertBatch("2100");

        assertEquals(1, dao.assignBatch(List.of(1L, 2L), lote));

        assertEquals(new Receipt(1L, BRUNO, LOTE_SEPTIEMBRE, ReceiptStatus.ISSUED, null),
                dao.findByIds(List.of(1L)).get(0));
    }

    @Test
    void assignBatchSoloAsignaRecibosGenerados() {
        jdbc.update("UPDATE receipt SET status = 'COLLECTED' WHERE id = 2");

        assertEquals(0, dao.assignBatch(List.of(2L), dao.insertBatch("2100")));
    }

    @Test
    void assignBatchSinRecibosNoHaceNada() {
        assertEquals(0, dao.assignBatch(List.of(), dao.insertBatch("2100")));
    }
}
