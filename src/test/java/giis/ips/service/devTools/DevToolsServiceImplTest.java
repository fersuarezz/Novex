package giis.ips.service.devTools;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.exception.ApplicationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Carga los scripts de verdad: si alguien rompe schema.sql o data.sql, falla aquí y no el día de la revisión.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "app.devtools.enabled=true")
@Import({DevToolsServiceImpl.class, MariaDbTestConfig.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED) // los scripts recrean el esquema y hacen sus propios COMMIT
class DevToolsServiceImplTest {

    @Autowired
    private DevToolsService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void losDatosDeEjemploSeCarganSinErrores() {
        assertDoesNotThrow(() -> service.loadInitialData());

        assertTrue(count("facility") > 0);
        assertTrue(count("user") > 0);
    }

    @Test
    void inicializarEnBlancoDejaLasTablasVacias() throws ApplicationException {
        service.loadInitialData();

        service.resetSchema();

        assertEquals(0, count("facility"));
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM `" + table + "`", Integer.class);
    }
}
