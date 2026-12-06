package giis.ips.service.devTools;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DevToolsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.datasource.init.ScriptException;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;

@ConditionalOnProperty(name = "app.devtools.enabled", havingValue = "true")
@Service
public class DevToolsServiceImpl implements DevToolsService {

    private static final Logger logger = LoggerFactory.getLogger(DevToolsServiceImpl.class);

    private static final String SCHEMA_PATH = "schema.sql";
    private static final String DATA_PATH = "data.sql";
    private final DataSource dataSource;

    public DevToolsServiceImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void resetSchema() throws DevToolsException {
        runScript(SCHEMA_PATH);
    }

    @Override
    public void loadInitialData() throws DevToolsException {
        resetSchema();
        runScript(DATA_PATH);
    }

    private void runScript(String script) throws DevToolsException {
        try {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(new ClassPathResource(script));
            populator.execute(dataSource);
        } catch (ScriptException e) {
            logger.warn("Error al ejecutar {}", script, e);
            throw new DevToolsException("devtools.scriptError", script);
        } catch (DataAccessException e) {
            logger.warn("Base de datos no disponible al ejecutar {}", script, e);
            throw new DevToolsException("devtools.dbUnavailable");
        }
    }
}
