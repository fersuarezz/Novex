package giis.ips.repository.user;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.model.employee.EmployeeDto;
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

        assertEquals(Role.CLIENT, sergio.role());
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
        assertNull(carlos.currentWorkday());
    }

    @Test
    void getActiveEmployeeByIdDevuelveElEmpleado() {
        EmployeeDto carlos = dao.getActiveEmployeeById(2).orElseThrow();

        assertEquals("Carlos", carlos.name());
        assertEquals("11111111H", carlos.nif());
        assertNull(carlos.teamId());
        assertNull(carlos.currentWorkday());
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
        jdbc.update("UPDATE employee SET team_id = 1 WHERE id IN (9, 11)");

        assertEquals(List.of(3L, 9L), dao.findActiveTeammateIds(1, 2).stream().sorted().toList());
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

        EmployeeDto marta = dao.getActiveEmployeeById(2).orElseThrow();
        assertEquals("22222222J", marta.nif());
        assertEquals("Marta", marta.name());
        assertEquals("Perez Gil", marta.surname());
        assertEquals("marta@example.com", marta.email());
        assertTrue(dao.existsByNif("22222222J"));
        assertFalse(dao.existsByNif("11111111H"));
        assertTrue(dao.existsByEmail("marta@example.com"));
        assertFalse(dao.existsByEmail("carlos@example.com"));
    }

    @Test
    void updateNoTocaRolNiEstadoActivo() {
        dao.update(2, new UpdateUserDto("22222222J", "Marta", "Perez Gil", "marta@example.com"));

        UserDto marta = dao.getById(2).orElseThrow();
        assertEquals(Role.EMPLOYEE, marta.role());
        assertTrue(marta.active());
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
        return new NewUserDto(nif, "Nuevo", "Usuario", email, Role.EMPLOYEE, true);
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

    @Test
    void getActiveInstructorsSoloDevuelveEmpleadosMarcadosComoEntrenadores() {
        assertTrue(dao.getActiveInstructors().isEmpty());

        hacerEntrenador(2);

        assertEquals(List.of(2L), dao.getActiveInstructors().stream().map(EmployeeDto::id).toList());
    }

    @Test
    void getActiveInstructorByIdSoloEncuentraEntrenadoresActivos() {
        assertTrue(dao.getActiveInstructorById(2).isEmpty());

        hacerEntrenador(2);

        assertEquals("Carlos", dao.getActiveInstructorById(2).orElseThrow().name());
        assertTrue(dao.getActiveInstructorById(1).isEmpty()); // administrador
        assertTrue(dao.getActiveInstructorById(8).isEmpty()); // cliente

        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 2");
        assertTrue(dao.getActiveInstructorById(2).isEmpty());
        assertTrue(dao.getActiveInstructors().isEmpty());
    }

    @Test
    void losEntrenadoresNoSeOfrecenParaFormarEquipo() {
        assertTrue(dao.getActiveEmployeesWithoutTeam().stream().anyMatch(u -> u.id() == 2));

        hacerEntrenador(2);

        assertTrue(dao.getActiveEmployeesWithoutTeam().stream().noneMatch(u -> u.id() == 2));
    }

    private void hacerEntrenador(long employeeId) {
        jdbc.update("UPDATE employee SET is_instructor = TRUE WHERE id = ?", employeeId);
    }
}
