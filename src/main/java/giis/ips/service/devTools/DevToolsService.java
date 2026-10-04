package giis.ips.service.devTools;

import giis.ips.domain.exception.DevToolsException;

public interface DevToolsService {

    void resetSchema() throws DevToolsException;
    void loadInitialData() throws DevToolsException;

}
