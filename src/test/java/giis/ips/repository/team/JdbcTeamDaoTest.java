package giis.ips.repository.team;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.team.TeamDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcTeamDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
class JdbcTeamDaoTest {

    @Autowired
    private TeamDao dao;

    @Test
    void getAllDevuelveLosEquiposConMiembrosEInstalaciones() {
        List<TeamDto> equipos = dao.getAll();

        assertEquals(1, equipos.size());
        TeamDto norte = equipos.get(0);
        assertEquals("Mantenimiento Norte", norte.name());
        assertEquals(List.of(2L, 3L), norte.members().stream().map(UserDto::id).toList());
        assertEquals(List.of(1L), norte.facilities().stream().map(FacilityDto::id).toList());
    }

    @Test
    void findByIdDevuelveElEquipoConMiembrosEInstalaciones() {
        TeamDto norte = dao.findById(1).orElseThrow();

        assertEquals("Mantenimiento Norte", norte.name());
        assertEquals(List.of(2L, 3L), norte.members().stream().map(UserDto::id).toList());
        assertEquals(List.of(1L), norte.facilities().stream().map(FacilityDto::id).toList());
    }

    @Test
    void findByIdInexistenteDevuelveVacio() {
        assertTrue(dao.findById(99).isEmpty());
    }

    @Test
    void existsByNameDistingueNombresExistentes() {
        assertTrue(dao.existsByName("Mantenimiento Norte"));
        assertFalse(dao.existsByName("Equipo Centro"));
    }

    @Test
    void createInsertaYAsignaMiembrosEInstalaciones() {
        long id = dao.create("Equipo Centro");
        dao.assignMembers(id, List.of(9L, 10L));
        dao.assignFacilities(id, List.of(5L, 6L));

        TeamDto nuevo = dao.getAll().stream().filter(t -> t.id() == id).findFirst().orElseThrow();
        assertEquals("Equipo Centro", nuevo.name());
        assertEquals(List.of(10L, 9L), nuevo.members().stream().map(UserDto::id).toList());
        assertEquals(List.of(5L, 6L), nuevo.facilities().stream().map(FacilityDto::id).toList());
    }

    @Test
    void createConNombreRepetidoFalla() {
        assertThrows(DuplicateKeyException.class, () -> dao.create("Mantenimiento Norte"));
    }
}
