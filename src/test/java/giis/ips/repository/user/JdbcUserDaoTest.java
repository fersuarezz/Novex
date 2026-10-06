package giis.ips.repository.user;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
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
}
