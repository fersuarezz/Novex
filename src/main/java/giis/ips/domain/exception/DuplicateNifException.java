package giis.ips.domain.exception;

import java.io.Serial;

/**
 * Lanzada por la capa de persistencia cuando la base de datos rechaza un NIF ya existente.
 * NO LANZAR DESDE LA CAPA DE SERVICIO
 */
public class DuplicateNifException extends PersistenceException {
    @Serial
    private static final long serialVersionUID = 1L;

    public DuplicateNifException(Throwable cause) {
        super(cause);
    }
}
