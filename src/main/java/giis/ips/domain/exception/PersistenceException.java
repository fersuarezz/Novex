package giis.ips.domain.exception;

import java.io.Serial;

/**
 * Base de los errores que la capa de persistencia traduce a partir de los de la base de datos.
 * NO LANZAR DESDE LA CAPA DE SERVICIO
 */
public abstract class PersistenceException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    protected PersistenceException(Throwable cause) {
        super(cause);
    }
}
