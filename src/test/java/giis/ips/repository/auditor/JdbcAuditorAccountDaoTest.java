package giis.ips.repository.auditor;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.auditor.AuditorAccountDto;
import giis.ips.domain.model.auditor.AuditorCredentials;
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
        dao.insert(1, "hash", DECEMBER);

        assertEquals(List.of(new AuditorAccountDto(1, "12345678Z", "Laura", "Garcia Lopez", "laura@example.com",
                DECEMBER, true)), dao.getAll());
        assertEquals(dao.getAll().get(0), dao.findById(1).orElseThrow());
        assertTrue(dao.findById(2).isEmpty());
    }

    @Test
    void primeroLasQueMasTardeCaducan() {
        dao.insert(1, "hash", DECEMBER.minusDays(1));
        dao.insert(2, "hash", DECEMBER);

        assertEquals(List.of(2L, 1L), dao.getAll().stream().map(AuditorAccountDto::userId).toList());
    }

    @Test
    void lasCredencialesSeBuscanPorElCorreo() {
        dao.insert(1, "hash", DECEMBER);

        assertEquals(Optional.of(new AuditorCredentials(1, "hash", DECEMBER)),
                dao.findCredentialsByEmail("laura@example.com"));
        assertTrue(dao.findCredentialsByEmail("carlos@example.com").isEmpty());
    }

    @Test
    void sinContrasenaOConElUsuarioInactivoNoHayCredenciales() {
        jdbc.update("INSERT INTO auditor (id, expires_on) VALUES (1, '2026-12-31')");
        dao.insert(8, "hash", DECEMBER);

        assertTrue(dao.findCredentialsByEmail("laura@example.com").isEmpty());
        assertTrue(dao.findCredentialsByEmail("sergio@example.com").isEmpty());
    }

    @Test
    void laCaducidadYLaContrasenaSeCambianPorSeparado() {
        dao.insert(1, "hash", DECEMBER);

        dao.updateExpiry(1, DECEMBER.plusYears(1));
        dao.updatePassword(1, "otro");

        assertEquals(Optional.of(new AuditorCredentials(1, "otro", DECEMBER.plusYears(1))),
                dao.findCredentialsByEmail("laura@example.com"));
    }

    @Test
    void unaCuentaEliminadaNoSeListaNiDejaEntrar() {
        dao.insert(1, "hash", DECEMBER);
        assertFalse(dao.isDeleted(1));

        dao.delete(1);

        assertTrue(dao.isDeleted(1));
        assertTrue(dao.getAll().isEmpty());
        assertTrue(dao.findById(1).isEmpty());
        assertTrue(dao.findCredentialsByEmail("laura@example.com").isEmpty());
        assertFalse(dao.isDeleted(2));
    }

    @Test
    void unaCuentaEliminadaSePuedeRecuperar() {
        dao.insert(1, "hash", DECEMBER);
        dao.delete(1);

        dao.restore(1, "otro", DECEMBER.plusYears(1));

        assertFalse(dao.isDeleted(1));
        assertEquals(Optional.of(new AuditorCredentials(1, "otro", DECEMBER.plusYears(1))),
                dao.findCredentialsByEmail("laura@example.com"));
    }
}
