package giis.ips.service.devTools;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;

@Service
public class DevToolsServiceImpl implements DevToolsService {

    private final static String SCHEMA_PATH = "schema.sql";
    private final static String DATA_PATH = "data.sql";
    private final DataSource dataSource;

    public DevToolsServiceImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void resetSchema() {
        runScript(SCHEMA_PATH);
    }

    @Override
    public void loadInitialData() {
        resetSchema();
        runScript(DATA_PATH);
    }

    private void runScript(String script) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource(script));
        populator.execute(dataSource);
    }
}
