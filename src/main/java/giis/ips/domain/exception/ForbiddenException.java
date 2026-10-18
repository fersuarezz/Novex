package giis.ips.domain.exception;

import java.io.Serial;

public class ForbiddenException extends ApplicationException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ForbiddenException(String key, Object... args) {
        super(key, args);
    }
}
