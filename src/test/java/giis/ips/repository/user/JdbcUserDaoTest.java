package giis.ips.repository.user;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcUserDao.class, MariaDbTestConfig.class})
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
    void getByIdConvierteElRolEnEnum() {
        UserDto laura = dao.getById(1).orElseThrow();

        assertEquals("Laura", laura.name());
        assertEquals(Role.ADMIN, laura.role());
    }

    @Test
    void getByIdDeClienteDevuelveRolUser() {
        UserDto sergio = dao.getById(8).orElseThrow();

        assertEquals(Role.USER, sergio.role());
        assertFalse(sergio.active());
    }

    @Test
    void getActiveEmployeesWithoutTeamSoloDevuelveEmpleadosActivos() {
        assertEquals(List.of(2L), dao.getActiveEmployeesWithoutTeam().stream().map(UserDto::id).toList());
    }

    @Test
    void getByIdInexistenteDevuelveVacio() {
        assertTrue(dao.getById(999).isEmpty());
    }

    @Test
    void getAllActiveEmployeesSoloDevuelveEmpleadosActivos() {
        List<EmployeeDto> empleados = dao.getAllActiveEmployees();

        assertEquals(List.of(2L), empleados.stream().map(EmployeeDto::id).toList());
        EmployeeDto carlos = empleados.get(0);
        assertEquals("11111111H", carlos.nif());
        assertEquals("carlos@example.com", carlos.email());
        assertNull(carlos.workday());
    }

    @Test
    void getActiveEmployeeByIdDevuelveElEmpleado() {
        EmployeeDto carlos = dao.getActiveEmployeeById(2).orElseThrow();

        assertEquals("Carlos", carlos.name());
        assertEquals("11111111H", carlos.nif());
        assertNull(carlos.teamId());
        assertNull(carlos.workday());
    }

    @Test
    void getActiveEmployeeByIdNoDevuelveUsuariosQueNoSonEmpleados() {
        assertTrue(dao.getActiveEmployeeById(1).isEmpty());   // ADMIN
        assertTrue(dao.getActiveEmployeeById(8).isEmpty());   // USER
    }

    @Test
    void getActiveEmployeeByIdInexistenteDevuelveVacio() {
        assertTrue(dao.getActiveEmployeeById(999).isEmpty());
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getActiveEmployeeByIdIncluyeElEquipo() {
        assertEquals(1L, dao.getActiveEmployeeById(2).orElseThrow().teamId());
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getActiveEmployeeByIdNoDevuelveEmpleadosInactivos() {
        assertTrue(dao.getActiveEmployeeById(11).isEmpty());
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
    void updateCambiaNombreApellidosYEmail() {
        dao.update(2, new UpdateUserDto("Marta", "Perez Gil", "marta@example.com"));

        UserDto marta = dao.getById(2).orElseThrow();
        assertEquals("Marta", marta.name());
        assertEquals("Perez Gil", marta.surname());
        assertTrue(dao.existsByEmail("marta@example.com"));
        assertFalse(dao.existsByEmail("carlos@example.com"));
    }

    @Test
    void updateNoTocaNifRolNiEstadoActivo() {
        dao.update(2, new UpdateUserDto("Marta", "Perez Gil", "marta@example.com"));

        UserDto marta = dao.getById(2).orElseThrow();
        assertEquals(Role.EMPLOYEE, marta.role());
        assertTrue(marta.active());
        assertTrue(dao.existsByNif("11111111H"));
    }

    @Test
    void updateNoAfectaAOtrosUsuarios() {
        dao.update(2, new UpdateUserDto("Marta", "Perez Gil", "marta@example.com"));

        UserDto laura = dao.getById(1).orElseThrow();
        assertEquals("Laura", laura.name());
        assertEquals("Garcia Lopez", laura.surname());
        assertTrue(dao.existsByEmail("laura@example.com"));
    }

    @Test
    void updateConElEmailDeOtroUsuarioLanzaDuplicateKey() {
        assertThrows(DuplicateKeyException.class,
                () -> dao.update(2, new UpdateUserDto("Carlos", "Martinez Ruiz", "laura@example.com")));
    }

    @Test
    void updateConElMismoEmailDelUsuarioNoFalla() {
        assertDoesNotThrow(() -> dao.update(2, new UpdateUserDto("Carlos", "Nuevo Apellido", "carlos@example.com")));
    }

    @Test
    void updateDeUsuarioInexistenteNoFalla() {
        assertDoesNotThrow(() -> dao.update(999, new UpdateUserDto("Nadie", "Nada", "nadie@example.com")));
    }

    @Test
    void deactivateDeUsuarioInexistenteNoFalla() {
        assertDoesNotThrow(() -> dao.deactivate(999));
    }
}
