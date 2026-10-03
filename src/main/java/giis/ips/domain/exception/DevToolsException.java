package giis.ips.domain.exception;

import java.io.Serial;

public class DevToolsException extends ApplicationException {
    @Serial
    private static final long serialVersionUID = 1L;

    public DevToolsException(String key, Object... args) {
        super(key, args);
    }
}
