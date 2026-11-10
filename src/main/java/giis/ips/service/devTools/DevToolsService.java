package giis.ips.service.devTools;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DevToolsException;
import jakarta.annotation.Nullable;

import java.util.List;

public interface DevToolsService {

    void resetSchema() throws DevToolsException;

    /**
     * Recrea la base de datos con los datos generales (data.sql) y, si se indica, los de un desarrollador encima.
     *
     * @param dataSet nombre de uno de {@link #listDataSets()}, o null para cargar solo los generales
     * @throws giis.ips.domain.exception.NotFoundException si no hay datos con ese nombre
     */
    void loadInitialData(@Nullable String dataSet) throws ApplicationException;

    /**
     * Nombres de los datos de cada desarrollador: data/data-{nombre}.sql en src/main/resources, por orden alfabético.
     */
    List<String> listDataSets() throws DevToolsException;

}
