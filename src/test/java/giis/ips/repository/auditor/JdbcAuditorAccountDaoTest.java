package giis.ips.repository.auditor;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.auditor.AuditorAccountDto;
import giis.ips.service.auditor.AuditorAccountDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcAuditorAccountDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/users-test-data.sql"})
class JdbcAuditorAccountDaoTest {

    private static final LocalDate DECEMBER = LocalDate.of(2026, 12, 31);

    @Autowired
    private AuditorAccountDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void unaCuentaNuevaSeListaConLosDatosDeSuUsuario() {
        jdbc.update("UPDATE `user` SET password_hash = 'hash' WHERE id = 1");
        dao.insert(1, DECEMBER);

        assertEquals(List.of(new AuditorAccountDto(1, "12345678Z", "Laura", "Garcia Lopez", "laura@example.com",
                DECEMBER, true)), dao.getAll());
        assertEquals(dao.getAll().get(0), dao.findById(1).orElseThrow());
        assertTrue(dao.findById(2).isEmpty());
    }

    @Test
    void sinContrasenaDeUsuarioLaCuentaNoPuedeIniciarSesion() {
        dao.insert(1, DECEMBER);

        assertFalse(dao.findById(1).orElseThrow().hasPassword());
    }

    @Test
    void primeroLasQueMasTardeCaducan() {
        dao.insert(1, DECEMBER.minusDays(1));
        dao.insert(2, DECEMBER);

        assertEquals(List.of(2L, 1L), dao.getAll().stream().map(AuditorAccountDto::userId).toList());
    }

    @Test
    void laCaducidadSeCambia() {
        dao.insert(1, DECEMBER);

        dao.updateExpiry(1, DECEMBER.plusYears(1));

        assertEquals(DECEMBER.plusYears(1), dao.findById(1).orElseThrow().expiresOn());
    }

    @Test
    void unaCuentaEliminadaNoSeLista() {
        dao.insert(1, DECEMBER);
        assertFalse(dao.isDeleted(1));

        dao.delete(1);

        assertTrue(dao.isDeleted(1));
        assertTrue(dao.getAll().isEmpty());
        assertTrue(dao.findById(1).isEmpty());
        assertFalse(dao.isDeleted(2));
    }

    @Test
    void unaCuentaEliminadaSePuedeRecuperar() {
        dao.insert(1, DECEMBER);
        dao.delete(1);

        dao.restore(1, DECEMBER.plusYears(1));

        assertFalse(dao.isDeleted(1));
        assertEquals(DECEMBER.plusYears(1), dao.findById(1).orElseThrow().expiresOn());
    }
}
