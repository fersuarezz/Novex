package giis.ips.domain.exception;

import java.io.Serial;

/**
 * Lanzada por la capa de persistencia cuando la base de datos rechaza un correo ya existente.
 * NO LANZAR DESDE LA CAPA DE SERVICIO
 */
public class DuplicateEmailException extends PersistenceException {
    @Serial
    private static final long serialVersionUID = 1L;

    public DuplicateEmailException(Throwable cause) {
        super(cause);
    }
}
