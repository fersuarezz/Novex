package giis.ips.repository.user;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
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
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void findActiveTeammateIdsExcluyeAlPropioEmpleado() {
        assertEquals(List.of(3L), dao.findActiveTeammateIds(1, 2));
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void findActiveTeammateIdsSoloDevuelveEmpleadosActivosDelEquipo() {
        jdbc.update("UPDATE `user` SET team_id = 1 WHERE id IN (9, 11)");

        assertEquals(List.of(3L, 9L), dao.findActiveTeammateIds(1, 2).stream().sorted().toList());
    }

    @Test
    void deleteEliminaElUsuario() {
        dao.delete(2);

        assertTrue(dao.getById(2).isEmpty());
        assertTrue(dao.getById(1).isPresent());
    }

    @Test
    void deleteEliminaTambienSusJornadas() {
        jdbc.update("INSERT INTO workday (type, contractStartDate, contractEndDate, startHour, activeDays, user_id) "
                + "VALUES ('FULL_TIME', '2026-01-01', '2026-12-31', '08:00:00', 124, 2)");

        dao.delete(2);

        Integer jornadas = jdbc.queryForObject("SELECT COUNT(*) FROM workday WHERE user_id = 2", Integer.class);
        assertEquals(0, jornadas);
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getWorkersWorkingOnFacilitySinTicketsOrdenaPorId() {
        assertEquals(List.of(2L, 3L), workerIds(1));
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getWorkersWorkingOnFacilityOrdenaPorTicketsAbiertos() {
        jdbc.update("INSERT INTO ticket (type, status, facility_id, assignee_id) VALUES ('INCIDENT', 'ASSIGNED', 1, 2)");

        assertEquals(List.of(3L, 2L), workerIds(1));
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getWorkersWorkingOnFacilityNoCuentaTicketsCerrados() {
        jdbc.update("INSERT INTO ticket (type, status, facility_id, assignee_id) VALUES ('INCIDENT', 'CLOSED', 1, 2)");

        assertEquals(List.of(2L, 3L), workerIds(1));
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getWorkersWorkingOnFacilitySinEquipoDevuelveVacio() {
        assertTrue(workerIds(5).isEmpty());
    }

    private List<Long> workerIds(long facilityId) {
        return dao.getWorkingOnFacilityOrderedByOpenedTickets(facilityId).stream().map(UserDto::id).toList();
    }
}
