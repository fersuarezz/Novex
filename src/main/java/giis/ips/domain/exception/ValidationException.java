package giis.ips.domain.exception;

import java.io.Serial;

public class ValidationException extends ApplicationException {
    @Serial
    private static final long serialVersionUID = 1L;

    public ValidationException(String key, Object... args) {
        super(key, args);
    }
}
