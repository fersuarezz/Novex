package giis.ips.repository.employee;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.employee.EmployeeDao;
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
@Import({JdbcEmployeeDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/users-test-data.sql"})
class JdbcEmployeeDaoTest {

    @Autowired
    private EmployeeDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void getActiveWithoutTeamSoloDevuelveEmpleadosActivos() {
        assertEquals(List.of(2L), dao.getActiveWithoutTeam().stream().map(UserDto::id).toList());
    }

    @Test
    void getAllActiveSoloDevuelveEmpleadosActivos() {
        List<EmployeeDto> empleados = dao.getAllActive();

        assertEquals(List.of(2L), empleados.stream().map(EmployeeDto::id).toList());
        EmployeeDto carlos = empleados.get(0);
        assertEquals("11111111H", carlos.nif());
        assertEquals("carlos@example.com", carlos.email());
        assertNull(carlos.currentWorkday());
    }

    @Test
    void getActiveByIdInexistenteDevuelveVacio() {
        assertTrue(dao.getActiveById(999).isEmpty());
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getActiveByIdIncluyeElEquipo() {
        assertEquals(1L, dao.getActiveById(2).orElseThrow().teamId());
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void findActiveTeammateIdsExcluyeAlPropioEmpleado() {
        assertEquals(List.of(3L), dao.findActiveTeammateIds(1, 2));
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getWorkersWorkingOnFacilitySinTicketsOrdenaPorId() {
        assertEquals(List.of(2L, 3L), workerIds(1));
    }

    @Test
    @Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
    void getWorkersWorkingOnFacilityNoCuentaTicketsCerrados() {
        jdbc.update("INSERT INTO ticket (type, status, facility_id, assignee_id) VALUES ('INCIDENT', 'CLOSED', 1, 2)");

        assertEquals(List.of(2L, 3L), workerIds(1));
    }

    private List<Long> workerIds(long facilityId) {
        return dao.getWorkingOnFacilityOrderedByOpenedTickets(facilityId).stream().map(UserDto::id).toList();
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

    private void hacerEntrenador(long employeeId) {
        jdbc.update("UPDATE employee SET is_instructor = TRUE WHERE id = ?", employeeId);
    }


    @Test
    void insertCreaLaFilaDeEmpleadoDeUnUsuarioExistente() {
        jdbc.update("INSERT INTO `user` (id, nif, name, surname, email, active) VALUES (20, '20202020K', 'Nuria', 'Gil', 'nuria@example.com', TRUE)");

        dao.insert(20, false);

        EmployeeDto nuria = dao.getActiveById(20).orElseThrow();
        assertEquals("Nuria", nuria.name());
        assertNull(nuria.teamId());
        assertTrue(dao.getActiveInstructors().isEmpty());
    }

    @Test
    void insertConInstructorTrueLoMarcaComoEntrenador() {
        jdbc.update("INSERT INTO `user` (id, nif, name, surname, email, active) VALUES (20, '20202020K', 'Nuria', 'Gil', 'nuria@example.com', TRUE)");

        dao.insert(20, true);

        assertTrue(dao.getActiveInstructorById(20).isPresent());
    }
}
