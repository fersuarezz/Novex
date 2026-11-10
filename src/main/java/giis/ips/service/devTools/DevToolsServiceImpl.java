package giis.ips.service.devTools;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DevToolsException;
import giis.ips.domain.exception.NotFoundException;
import jakarta.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.datasource.init.ScriptException;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DevToolsServiceImpl implements DevToolsService {

    private static final Logger logger = LoggerFactory.getLogger(DevToolsServiceImpl.class);

    private static final String SCHEMA_PATH = "schema.sql";
    private static final String DATA_PATH = "data.sql";
    /*
     * Van en una carpeta y no junto a data.sql porque buscar con comodines en la raíz del classpath
     * no funciona dentro del .war. Se busca con classpath*: para ver también los de src/test/resources.
     */
    private static final String DATA_SET_DIR = "data/";
    private static final Pattern DATA_SET_FILE = Pattern.compile("data-([a-z0-9_-]+)\\.sql");

    private final DataSource dataSource;
    private final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    public DevToolsServiceImpl(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void resetSchema() throws DevToolsException {
        runScript(SCHEMA_PATH);
    }

    @Override
    public void loadInitialData(@Nullable String dataSet) throws ApplicationException {
        // Se comprueba antes de borrar nada para no dejar la base de datos vacía por un nombre mal puesto
        if (dataSet != null && !listDataSets().contains(dataSet)) {
            throw new NotFoundException("devtools.dataSet.notFound", dataSet);
        }
        resetSchema();
        runScript(DATA_PATH);
        if (dataSet != null) {
            runScript(DATA_SET_DIR + "data-" + dataSet + ".sql");
        }
    }

    @Override
    public List<String> listDataSets() throws DevToolsException {
        try {
            return Arrays.stream(resolver.getResources("classpath*:" + DATA_SET_DIR + "data-*.sql"))
                    .map(Resource::getFilename)
                    .filter(Objects::nonNull)
                    .map(DATA_SET_FILE::matcher)
                    .filter(Matcher::matches)
                    .map(matcher -> matcher.group(1))
                    .distinct()
                    .sorted()
                    .toList();
        } catch (IOException e) {
            logger.warn("No se pudieron buscar los datos de los desarrolladores", e);
            throw new DevToolsException("devtools.scriptError", DATA_SET_DIR);
        }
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
