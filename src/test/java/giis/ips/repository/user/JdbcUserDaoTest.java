package giis.ips.repository.user;

import giis.ips.config.ClockConfig;
import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;


@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcUserDao.class, MariaDbTestConfig.class, ClockConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/users-test-data.sql"})
class JdbcUserDaoTest {

    @Autowired
    private UserDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void getAllActiveSoloDevuelveUsuariosActivos() {
        List<UserDto> activos = dao.getAllActive();

        assertFalse(activos.isEmpty());
        assertTrue(activos.stream().allMatch(UserDto::active));
    }

    @Test
    void getAllActiveNoIncluyeAlClienteInactivo() {
        assertTrue(dao.getAllActive().stream().noneMatch(u -> u.id() == 8));
    }

    @Test
    void getByIdDevuelveLosDatosDelUsuario() {
        UserDto laura = dao.getById(1).orElseThrow();

        assertEquals("Laura", laura.name());
        assertEquals("Garcia Lopez", laura.surname());
        assertTrue(laura.active());
    }

    @Test
    void getByIdDevuelveTambienUsuariosInactivos() {
        assertFalse(dao.getById(8).orElseThrow().active());
    }

    @Test
    void getRolesDevuelveElRolSegunLaTablaEnLaQueAparece() {
        assertEquals(Set.of(Role.ADMIN), dao.getRoles(1));
        assertEquals(Set.of(Role.EMPLOYEE), dao.getRoles(2));
        assertEquals(Set.of(Role.CLIENT), dao.getRoles(8));
    }

    @Test
    void getRolesDevuelveTodosLosRolesDeUnUsuarioConVarios() {
        jdbc.update("INSERT INTO employee (id) VALUES (1)");

        assertEquals(Set.of(Role.ADMIN, Role.EMPLOYEE), dao.getRoles(1));
    }

    @Test
    void getRolesDeUnUsuarioSinRolDevuelveVacio() {
        long id = dao.create(nuevo("33333333P", "nuevo@example.com"));

        assertTrue(dao.getRoles(id).isEmpty());
    }

    @Test
    void getRolesDeUsuarioInexistenteDevuelveVacio() {
        assertTrue(dao.getRoles(999).isEmpty());
    }

    @Test
    void getByIdInexistenteDevuelveVacio() {
        assertTrue(dao.getById(999).isEmpty());
    }

    @Test
    void getByIdsDevuelveLosUsuariosPedidosAunqueEstenInactivos() {
        List<UserDto> usuarios = dao.getByIds(List.of(1L, 8L));

        assertEquals(Set.of(1L, 8L), usuarios.stream().map(UserDto::id).collect(Collectors.toSet()));
    }

    @Test
    void getByIdsOmiteLosQueNoExisten() {
        assertEquals(List.of(1L), dao.getByIds(List.of(1L, 999L)).stream().map(UserDto::id).toList());
    }

    @Test
    void getByIdsSinIdentificadoresDevuelveVacio() {
        assertTrue(dao.getByIds(List.of()).isEmpty());
    }

    @Test
    void isAdminDevuelveTrueParaUnAdminActivo() {
        assertTrue(dao.isAdmin(1));
    }

    @Test
    void isAdminDevuelveFalseParaOtrosRoles() {
        assertFalse(dao.isAdmin(2));   // EMPLOYEE
        assertFalse(dao.isAdmin(8));   // USER
    }

    @Test
    void isAdminDevuelveFalseParaUnAdminInactivo() {
        jdbc.update("UPDATE `user` SET active = false WHERE id = 1");

        assertFalse(dao.isAdmin(1));
    }

    @Test
    void isAdminDevuelveFalseParaUsuarioInexistente() {
        assertFalse(dao.isAdmin(999));
    }

    @Test
    void deactivateDesactivaElUsuarioSinBorrarlo() {
        dao.deactivate(2);

        assertFalse(dao.getById(2).orElseThrow().active());
        assertTrue(dao.getAllActive().stream().noneMatch(u -> u.id() == 2));
    }

    @Test
    void deactivateNoAfectaAOtrosUsuarios() {
        dao.deactivate(2);

        assertTrue(dao.getById(1).orElseThrow().active());
    }

    @Test
    void deactivateConservaSusJornadas() {
        jdbc.update("INSERT INTO workday (type, contractStartDate, contractEndDate, startHour, activeDays, user_id) "
                + "VALUES ('FULL_TIME', '2026-01-01', '2026-12-31', '08:00:00', 124, 2)");

        dao.deactivate(2);

        Integer jornadas = jdbc.queryForObject("SELECT COUNT(*) FROM workday WHERE user_id = 2", Integer.class);
        assertEquals(1, jornadas);
    }

    @Test
    void deactivateMantieneReservadosElNifYElEmail() {
        dao.deactivate(2);

        assertTrue(dao.existsByNif("11111111H"));
        assertTrue(dao.existsByEmail("carlos@example.com"));
    }

    @Test
    void updateCambiaNifNombreApellidosYEmail() {
        dao.update(2, new UpdateUserDto("22222222J", "Marta", "Perez Gil", "marta@example.com"));

        UserDto marta = dao.getById(2).orElseThrow();
        assertEquals("Marta", marta.name());
        assertEquals("Perez Gil", marta.surname());
        assertTrue(dao.existsByNif("22222222J"));
        assertFalse(dao.existsByNif("11111111H"));
        assertTrue(dao.existsByEmail("marta@example.com"));
        assertFalse(dao.existsByEmail("carlos@example.com"));
    }

    @Test
    void updateNoTocaRolNiEstadoActivo() {
        dao.update(2, new UpdateUserDto("22222222J", "Marta", "Perez Gil", "marta@example.com"));

        assertEquals(Set.of(Role.EMPLOYEE), dao.getRoles(2));
        assertTrue(dao.getById(2).orElseThrow().active());
    }

    @Test
    void updateNoAfectaAOtrosUsuarios() {
        dao.update(2, new UpdateUserDto("22222222J", "Marta", "Perez Gil", "marta@example.com"));

        UserDto laura = dao.getById(1).orElseThrow();
        assertEquals("Laura", laura.name());
        assertEquals("Garcia Lopez", laura.surname());
        assertTrue(dao.existsByEmail("laura@example.com"));
    }

    @Test
    void updateConElEmailDeOtroUsuarioLanzaDuplicateEmail() {
        assertThrows(DuplicateEmailException.class,
                () -> dao.update(2, new UpdateUserDto("11111111H", "Carlos", "Martinez Ruiz", "laura@example.com")));
    }

    @Test
    void updateConElNifDeOtroUsuarioLanzaDuplicateNif() {
        assertThrows(DuplicateNifException.class,
                () -> dao.update(2, new UpdateUserDto("12345678Z", "Carlos", "Martinez Ruiz", "carlos@example.com")));
    }

    @Test
    void updateConElNifDeUnUsuarioInactivoLanzaDuplicateNif() {
        assertThrows(DuplicateNifException.class,
                () -> dao.update(2, new UpdateUserDto("77777777B", "Carlos", "Martinez Ruiz", "carlos@example.com")));
    }

    @Test
    void createConUnNifExistenteLanzaDuplicateNif() {
        assertThrows(DuplicateNifException.class, () -> dao.create(nuevo("11111111H", "otro@example.com")));
    }

    @Test
    void createConUnEmailExistenteLanzaDuplicateEmail() {
        assertThrows(DuplicateEmailException.class, () -> dao.create(nuevo("33333333P", "carlos@example.com")));
    }

    @Test
    void createConElEmailEnOtraCapitalizacionLanzaDuplicateEmail() {
        assertThrows(DuplicateEmailException.class, () -> dao.create(nuevo("33333333P", "CARLOS@example.com")));
    }

    private NewUserDto nuevo(String nif, String email) {
        return new NewUserDto(nif, "Nuevo", "Usuario", email, true);
    }

    @Test
    void updateConElMismoNifDelUsuarioNoFalla() {
        assertDoesNotThrow(() -> dao.update(2, new UpdateUserDto("11111111H", "Carlos", "Nuevo Apellido", "carlos@example.com")));
    }

    @Test
    void updateConElMismoEmailDelUsuarioNoFalla() {
        assertDoesNotThrow(() -> dao.update(2, new UpdateUserDto("11111111H", "Carlos", "Nuevo Apellido", "carlos@example.com")));
    }

    @Test
    void updateDeUsuarioInexistenteNoFalla() {
        assertDoesNotThrow(() -> dao.update(999, new UpdateUserDto("99999999R", "Nadie", "Nada", "nadie@example.com")));
    }

    @Test
    void deactivateDeUsuarioInexistenteNoFalla() {
        assertDoesNotThrow(() -> dao.deactivate(999));
    }


    @Test
    void createGuardaElUsuarioSinAsignarleNingunRol() {
        long id = dao.create(nuevo("33333333P", "nuevo@example.com"));

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM `user` WHERE id = ?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM employee WHERE id = ?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM admin WHERE id = ?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM client WHERE id = ?", Integer.class, id));
        assertTrue(dao.existsByNif("33333333P"));
        assertTrue(dao.existsByEmail("nuevo@example.com"));
    }

    @Test
    void createDejaAlUsuarioActivoYConRolSegunSuFilaDeRol() {
        long id = dao.create(nuevo("33333333P", "nuevo@example.com"));
        jdbc.update("INSERT INTO employee (id) VALUES (?)", id);

        assertTrue(dao.getById(id).orElseThrow().active());
        assertEquals(Set.of(Role.EMPLOYEE), dao.getRoles(id));
    }

    @Test
    void unAuditorTieneElRolHastaElUltimoDiaDeSuCuentaIncluido() {
        jdbc.update("INSERT INTO auditor (id, expires_on) VALUES (1, ?)", Date.valueOf(LocalDate.now()));
        jdbc.update("INSERT INTO auditor (id, expires_on) VALUES (2, ?)", Date.valueOf(LocalDate.now().minusDays(1)));

        assertEquals(Set.of(Role.ADMIN, Role.AUDITOR), dao.getRoles(1));
        assertEquals(Set.of(Role.EMPLOYEE), dao.getRoles(2));
    }

    @Test
    void unaCuentaDeAuditorEliminadaNoDaElRolYElUsuarioSePuedeReactivar() {
        jdbc.update("INSERT INTO auditor (id, expires_on, deleted_at) VALUES (2, ?, CURRENT_TIMESTAMP)",
                Date.valueOf(LocalDate.now()));
        dao.deactivate(2);

        dao.activate(2);

        assertEquals(Set.of(Role.EMPLOYEE), dao.getRoles(2));
        assertTrue(dao.getById(2).orElseThrow().active());
    }

    @Test
    void sinContrasenaNoHayCredenciales() {
        assertTrue(dao.findCredentialsByEmail("laura@example.com").isEmpty());
        assertTrue(dao.findPasswordHash(1).isEmpty());
    }

    @Test
    void laContrasenaSeGuardaYSeBuscaPorCorreoParaCualquierRol() {
        dao.setPassword(1, "hash-laura");
        dao.setPassword(2, "hash-carlos");

        assertEquals("hash-laura", dao.findCredentialsByEmail("laura@example.com").orElseThrow().passwordHash());
        assertEquals(1, dao.findCredentialsByEmail("laura@example.com").orElseThrow().userId());
        assertEquals(2, dao.findCredentialsByEmail("carlos@example.com").orElseThrow().userId());
        assertEquals("hash-laura", dao.findPasswordHash(1).orElseThrow());
    }

    @Test
    void unUsuarioInactivoNoTieneCredenciales() {
        dao.setPassword(8, "hash-sergio");

        assertTrue(dao.findCredentialsByEmail("sergio@example.com").isEmpty());
    }

    @Test
    void desactivarAUnEmpleadoLeQuitaLaPosibilidadDeEntrar() {
        dao.setPassword(2, "hash-carlos");
        dao.deactivate(2);

        assertTrue(dao.findCredentialsByEmail("carlos@example.com").isEmpty());
    }

    @Test
    void sePuedeQuitarLaContrasena() {
        dao.setPassword(1, "hash-laura");

        dao.setPassword(1, null);

        assertTrue(dao.findCredentialsByEmail("laura@example.com").isEmpty());
        assertTrue(dao.findPasswordHash(1).isEmpty());
    }
}
