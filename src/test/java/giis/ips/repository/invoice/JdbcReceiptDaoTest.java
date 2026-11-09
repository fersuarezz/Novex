package giis.ips.repository.invoice;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.invoice.Intake;
import giis.ips.domain.model.invoice.IntakeFile;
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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    private static final LocalDate HOY = LocalDate.of(2026, 11, 7);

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

    @Test
    void findBatchDevuelveElLote() {
        assertEquals(Optional.of(new ReceiptBatch(LOTE_SEPTIEMBRE, "2100", LocalDateTime.of(2026, 9, 2, 9, 0))),
                dao.findBatch(LOTE_SEPTIEMBRE));
        assertTrue(dao.findBatch(99L).isEmpty());
    }

    // --- Respuesta del banco ---

    @Test
    void insertIntakeGuardaLaRespuestaConSuFichero() {
        byte[] contenido = "batchId;receiptId;reason\n1;1;Sin fondos".getBytes(StandardCharsets.UTF_8);

        long id = dao.insertIntake(LOTE_SEPTIEMBRE, "2100", HOY, new IntakeFile("respuesta.csv", contenido));

        assertEquals(Optional.of(new Intake(id, LOTE_SEPTIEMBRE, HOY, "respuesta.csv")),
                dao.findIntakeByBatch(LOTE_SEPTIEMBRE));
        IntakeFile guardado = dao.findIntakeFile(LOTE_SEPTIEMBRE).orElseThrow();
        assertEquals("respuesta.csv", guardado.fileName());
        assertArrayEquals(contenido, guardado.content());
    }

    @Test
    void unLoteSoloTieneUnaRespuesta() {
        IntakeFile fichero = new IntakeFile("respuesta.json", "{}".getBytes());
        dao.insertIntake(LOTE_SEPTIEMBRE, "2100", HOY, fichero);

        assertThrows(DataIntegrityViolationException.class,
                () -> dao.insertIntake(LOTE_SEPTIEMBRE, "2100", HOY, fichero));
    }

    @Test
    void unLoteSinRespuestaNoTieneFichero() {
        assertTrue(dao.findIntakeByBatch(LOTE_SEPTIEMBRE).isEmpty());
        assertTrue(dao.findIntakeFile(LOTE_SEPTIEMBRE).isEmpty());
    }

    @Test
    void returnReceiptDevuelveElReciboEmitidoDelLote() {
        assertTrue(dao.returnReceipt(1L, LOTE_SEPTIEMBRE, "Sin fondos"));

        assertEquals(new Receipt(1L, BRUNO, LOTE_SEPTIEMBRE, ReceiptStatus.RETURNED, "Sin fondos"),
                dao.findByIds(List.of(1L)).get(0));
    }

    @Test
    void returnReceiptNoCambiaRecibosDeOtroLoteNiNoEmitidos() {
        assertFalse(dao.returnReceipt(1L, dao.insertBatch("2100"), "Sin fondos"));
        assertFalse(dao.returnReceipt(2L, LOTE_SEPTIEMBRE, "Sin fondos"));

        jdbc.update("UPDATE receipt SET status = 'COLLECTED' WHERE id = 1");
        assertFalse(dao.returnReceipt(1L, LOTE_SEPTIEMBRE, "Sin fondos"));
    }

    @Test
    void collectIssuedCobraLosEmitidosDelLoteQueNoSeHanDevuelto() {
        long lote = dao.insertBatch("2100");
        dao.assignBatch(List.of(2L, 3L, 4L), lote);
        dao.returnReceipt(3L, lote, "Cuenta cancelada");

        assertEquals(2, dao.collectIssued(lote));

        assertEquals(List.of(ReceiptStatus.COLLECTED, ReceiptStatus.RETURNED, ReceiptStatus.COLLECTED),
                dao.findByIds(List.of(2L, 3L, 4L)).stream().map(Receipt::status).toList());
        assertEquals(new Receipt(1L, BRUNO, LOTE_SEPTIEMBRE, ReceiptStatus.ISSUED, null),
                dao.findByIds(List.of(1L)).get(0));
    }
}
