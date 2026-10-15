package giis.ips.repository.facility;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.service.facility.FacilityDao;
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
@Import({JdbcFacilityDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
class JdbcFacilityDaoTest {

    @Autowired
    private FacilityDao dao;

    @Test
    void getAllDevuelveInstalaciones() {
        List<FacilityDto> libres = dao.getAll();

        assertFalse(libres.isEmpty());
    }

    @Test
    void existsDevuelveTrueSiLaInstalacionExiste() {
        assertTrue(dao.exists(5));
    }

    @Test
    void existsDevuelveFalseSiLaInstalacionNoExiste() {
        assertFalse(dao.exists(999));
    }
}
