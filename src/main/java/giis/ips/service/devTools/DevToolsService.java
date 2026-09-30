package giis.ips.service.devTools;

import giis.ips.model.exceptions.DevToolsException;

public interface DevToolsService {

    void resetSchema() throws DevToolsException;
    void loadInitialData() throws DevToolsException;

}
