package giis.ips.service.devTools;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DevToolsException;

public interface DevToolsService {

    void resetSchema() throws DevToolsException;

    /**
     * Recrea la base de datos con los datos de ejemplo (data.sql).
     */
    void loadInitialData() throws ApplicationException;

}
