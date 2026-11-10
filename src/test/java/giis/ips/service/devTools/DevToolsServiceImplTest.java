package giis.ips.service.devTools;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Carga los scripts de verdad: si alguien rompe data.sql o su data-{nombre}.sql, falla aquí y no el día de la revisión.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({DevToolsServiceImpl.class, MariaDbTestConfig.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED) // los scripts recrean el esquema y hacen sus propios COMMIT
class DevToolsServiceImplTest {

    @Autowired
    private DevToolsService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void encuentraLosDatosDeCadaDesarrolladorPorElNombreDelFichero() throws ApplicationException {
        List<String> dataSets = service.listDataSets();

        assertTrue(dataSets.contains("prueba"), () -> "No está data-prueba.sql: " + dataSets);
        assertEquals(dataSets.stream().sorted().distinct().toList(), dataSets);
    }

    @Test
    void sinDatosDeDesarrolladorSoloCargaLosGenerales() throws ApplicationException {
        service.loadInitialData(null);

        assertEquals(15, count("facility"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM facility WHERE id = 1000", Integer.class));
    }

    @Test
    void losDatosDelDesarrolladorSeCarganEncimaDeLosGenerales() throws ApplicationException {
        service.loadInitialData("prueba");

        assertEquals(16, count("facility"));
        assertEquals("Pista de pruebas", jdbc.queryForObject("SELECT name FROM facility WHERE id = 1000", String.class));
    }

    @Test
    void losDatosDeTodosLosDesarrolladoresSeCarganSinErrores() throws ApplicationException {
        for (String dataSet : service.listDataSets()) {
            assertDoesNotThrow(() -> service.loadInitialData(dataSet), "data-" + dataSet + ".sql");
        }
    }

    @Test
    void unosDatosQueNoExistenNoBorranLaBaseDeDatos() throws ApplicationException {
        service.loadInitialData(null);

        NotFoundException e = assertThrows(NotFoundException.class, () -> service.loadInitialData("../schema"));

        assertEquals("devtools.dataSet.notFound", e.getKey());
        assertEquals(15, count("facility"));
    }

    @Test
    void inicializarEnBlancoDejaLasTablasVacias() throws ApplicationException {
        service.loadInitialData(null);

        service.resetSchema();

        assertEquals(0, count("facility"));
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }
}
