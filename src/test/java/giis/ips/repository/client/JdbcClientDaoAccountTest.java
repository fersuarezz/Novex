package giis.ips.repository.client;

import giis.ips.config.ClockConfig;
import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.client.ClientCredentials;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.MemberRegistration;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserIdentity;
import giis.ips.domain.model.invoice.PayerDto;
import giis.ips.repository.invoice.JdbcReceiptDao;
import giis.ips.repository.user.JdbcUserDao;
import giis.ips.service.invoice.ReceiptDao;
import giis.ips.service.client.ClientDao;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cuenta del socio: registro, contraseña, perfil y baja, que conserva la fila de cliente por sus recibos.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcClientDao.class, JdbcUserDao.class, JdbcReceiptDao.class, MariaDbTestConfig.class,
        ClockConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/courses-test-data.sql"})
class JdbcClientDaoAccountTest {

    private static final MemberRegistration REGISTRATION = new MemberRegistration(
            LocalDate.of(1990, 5, 1), "ES1121000418450200051336", "hash", Instant.parse("2026-11-23T10:00:00Z"), true);

    @Autowired
    private ClientDao clientDao;

    @Autowired
    private UserDao userDao;

    @Autowired
    private ReceiptDao receiptDao;

    @Autowired
    private JdbcTemplate jdbc;

    private long newUser(String nif, String email) {
        jdbc.update("INSERT INTO `user` (nif, name, surname, email, active) VALUES (?, 'Nuevo', 'Socio', ?, TRUE)",
                nif, email);
        return jdbc.queryForObject("SELECT id FROM `user` WHERE nif = ?", Long.class, nif);
    }

    @Test
    void unUsuarioRegistradoComoSocioTieneSuPerfilYSuRolDeCliente() {
        long id = newUser("99999999R", "nuevo@example.com");

        clientDao.insert(id, REGISTRATION);

        assertTrue(clientDao.isMember(id));
        assertEquals(Set.of(Role.CLIENT), userDao.getRoles(id));
        assertEquals(Optional.of(new ClientProfileDto(id, "99999999R", "Nuevo", "Socio", "nuevo@example.com",
                LocalDate.of(1990, 5, 1), "ES1121000418450200051336", true)), clientDao.findProfile(id));
        assertNotNull(jdbc.queryForObject("SELECT terms_accepted_at FROM client WHERE id = ?",
                java.sql.Timestamp.class, id));
    }

    @Test
    void lasCredencialesSonLasDelSocioActivoConContrasena() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);

        assertEquals(Optional.of(new ClientCredentials(id, "hash")), clientDao.findCredentialsByEmail("nuevo@example.com"));
        // Sin contraseña (cargado por las herramientas de desarrollo) no se puede entrar
        assertTrue(clientDao.findCredentialsByEmail("carla@example.com").isEmpty());
        assertTrue(clientDao.findCredentialsByEmail("nadie@example.com").isEmpty());
    }

    @Test
    void unSocioInactivoNoPuedeEntrar() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = ?", id);

        assertTrue(clientDao.findCredentialsByEmail("nuevo@example.com").isEmpty());
    }

    @Test
    void laBajaVaciaLosDatosPersonalesPeroConservaLaFilaYLosRecibos() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        jdbc.update("INSERT INTO receipt (client_id, status) VALUES (?, 'COLLECTED')", id);

        clientDao.markDeleted(id);

        assertFalse(clientDao.isMember(id));
        assertTrue(clientDao.hasRow(id));
        assertTrue(clientDao.findProfile(id).isEmpty());
        assertTrue(clientDao.findCredentialsByEmail("nuevo@example.com").isEmpty());
        assertFalse(clientDao.existsActive(id));
        assertTrue(clientDao.getById(id).isEmpty());
        assertEquals(Set.of(), userDao.getRoles(id));
        assertNull(jdbc.queryForObject("SELECT iban FROM client WHERE id = ?", String.class, id));
        assertNull(jdbc.queryForObject("SELECT birth_date FROM client WHERE id = ?", java.sql.Date.class, id));
        assertNull(jdbc.queryForObject("SELECT password_hash FROM client WHERE id = ?", String.class, id));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM receipt WHERE client_id = ?", Integer.class, id));
    }

    @Test
    void laBajaSacaAlSocioDeSuFamilia() {
        jdbc.update("INSERT INTO family () VALUES ()");
        jdbc.update("UPDATE client SET family_id = (SELECT MAX(id) FROM family) WHERE id IN (4, 5)");

        clientDao.markDeleted(4);

        assertNull(jdbc.queryForObject("SELECT family_id FROM client WHERE id = 4", Long.class));
        assertFalse(clientDao.hasFamily(5));
    }

    @Test
    void anonimizarAlUsuarioConservaLaFilaSinSusDatosYLoDesactiva() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);

        userDao.anonymize(id);

        assertFalse(userDao.existsByNif("99999999R"));
        assertFalse(userDao.existsByEmail("nuevo@example.com"));
        assertFalse(userDao.getById(id).orElseThrow().active());
        // El mismo NIF y correo pueden volver a registrarse
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM `user` WHERE nif = '99999999R'", Integer.class));
    }

    @Test
    void quienSeDioDeBajaPuedeVolverAHacerseSocioSiConservaLaFila() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        clientDao.markDeleted(id);

        clientDao.reactivate(id, new MemberRegistration(LocalDate.of(1991, 1, 2), "ES9121000418450200051332", "otro",
                Instant.parse("2026-12-01T10:00:00Z"), false));

        assertTrue(clientDao.isMember(id));
        assertEquals(LocalDate.of(1991, 1, 2), clientDao.findProfile(id).orElseThrow().birthDate());
        assertEquals(Optional.of(new ClientCredentials(id, "otro")), clientDao.findCredentialsByEmail("nuevo@example.com"));
        assertEquals(Set.of(Role.CLIENT), userDao.getRoles(id));
    }

    @Test
    void rectificarLosDatosDelSocioLosGuarda() {
        clientDao.updateDetails(4, LocalDate.of(1985, 3, 3), "ES7921000813610123456789", true);

        ClientProfileDto profile = clientDao.findProfile(4).orElseThrow();
        assertEquals(LocalDate.of(1985, 3, 3), profile.birthDate());
        assertEquals("ES7921000813610123456789", profile.iban());
    }

    @Test
    void unEmpleadoOAdministradorNoEsSocioHastaQueSeRegistra() {
        assertFalse(clientDao.isMember(2));
        assertFalse(clientDao.hasRow(2));
        assertEquals(Optional.of(new UserIdentity(2, "ana@example.com", true)), userDao.findByNif("11111111H"));

        clientDao.insert(2, REGISTRATION);

        assertTrue(clientDao.isMember(2));
        assertTrue(userDao.getRoles(2).contains(Role.CLIENT));
    }

    @Test
    void sinUsuarioConEseNifNoHayIdentidad() {
        assertTrue(userDao.findByNif("00000000T").isEmpty());
    }

    @Test
    void losRecibosConservanElNombreYNifDelPagadorSoloParaLosDeSuCliente() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        long receipt = receiptDao.insert(id);
        long other = receiptDao.insert(4);

        receiptDao.keepPayer(id, new PayerDto("Nuevo Socio", "99999999R"), java.time.LocalDateTime.now().minusYears(6));

        assertEquals(java.util.Map.of(id, new PayerDto("Nuevo Socio", "99999999R")),
                receiptDao.findPayers(java.util.List.of(id, 4L)));
        assertNull(jdbc.queryForObject("SELECT payer_name FROM receipt WHERE id = ?", String.class, other));
        assertEquals("Nuevo Socio", jdbc.queryForObject("SELECT payer_name FROM receipt WHERE id = ?", String.class, receipt));
    }

    @Test
    void sinPagadoresConservadosNoHayNada() {
        assertTrue(receiptDao.findPayers(java.util.List.of(4L)).isEmpty());
        assertTrue(receiptDao.findPayers(java.util.List.of()).isEmpty());
    }

    @Test
    void soloSeConservaElPagadorDeLosRecibosQueAunNoCumplieronElPlazo() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        long antiguo = receiptDao.insert(id);
        long reciente = receiptDao.insert(id);
        jdbc.update("UPDATE receipt SET created_at = ? WHERE id = ?", java.sql.Timestamp.valueOf("2020-01-15 10:00:00"), antiguo);

        receiptDao.keepPayer(id, new PayerDto("Nuevo Socio", "99999999R"), java.time.LocalDateTime.now().minusYears(6));

        assertNull(jdbc.queryForObject("SELECT payer_name FROM receipt WHERE id = ?", String.class, antiguo));
        assertEquals("Nuevo Socio", jdbc.queryForObject("SELECT payer_name FROM receipt WHERE id = ?", String.class, reciente));
    }

    @Test
    void alCumplirseElPlazoSeBorraElPagadorSoloDeLosRecibosCaducados() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        long caducado = receiptDao.insert(id);
        long vigente = receiptDao.insert(id);
        jdbc.update("UPDATE receipt SET payer_name = 'Nuevo Socio', payer_nif = '99999999R' WHERE id IN (?, ?)", caducado, vigente);
        jdbc.update("UPDATE receipt SET created_at = ? WHERE id = ?", java.sql.Timestamp.valueOf("2021-01-15 10:00:00"), caducado);

        assertEquals(1, receiptDao.purgePayers(java.time.LocalDateTime.of(2022, 1, 1, 0, 0)));

        assertNull(jdbc.queryForObject("SELECT payer_name FROM receipt WHERE id = ?", String.class, caducado));
        assertNull(jdbc.queryForObject("SELECT payer_nif FROM receipt WHERE id = ?", String.class, caducado));
        assertEquals("Nuevo Socio", jdbc.queryForObject("SELECT payer_name FROM receipt WHERE id = ?", String.class, vigente));
    }

    @Test
    void darseDeBajaRetiraElConsentimientoDeComunicaciones() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);

        clientDao.markDeleted(id);

        assertFalse(jdbc.queryForObject("SELECT accepts_communications FROM client WHERE id = ?", Boolean.class, id));
    }

    @Test
    void unSocioDadoDeBajaNoTieneIbanYNoApareceEnLosIbans() {
        long id = newUser("99999999R", "nuevo@example.com");
        clientDao.insert(id, REGISTRATION);
        clientDao.markDeleted(id);

        // La pantalla de recibos pide el IBAN de todos los clientes, también de los dados de baja
        assertEquals(java.util.Map.of(4L, "ES9121000418450200051332"), clientDao.getIbans(java.util.List.of(4L, id)));
    }
}
