package giis.ips.service.audit;

import java.util.Optional;

/** El usuario que está usando la aplicación, para las acciones cuyo servicio no recibe quién las hace. */
public interface CurrentUser {

    /** Vacío fuera de una petición web (p. ej. una tarea en segundo plano). */
    Optional<Long> id();
}
