package giis.ips.domain.model.audit;

import jakarta.annotation.Nullable;

import java.util.Objects;

/**
 * Quién hace una acción auditada. Los servicios que reciben el id del usuario lo pasan con {@link #user}; los que no
 * (porque lo hace quien está en la sesión, p. ej. el administrador al exportar un lote) usan {@link #CURRENT_USER}; lo
 * que la aplicación hace sola, {@link #SYSTEM}.
 *
 * @param kind   de dónde sale el actor
 * @param userId solo en {@link Kind#USER}
 */
public record AuditActor(Kind kind, @Nullable Long userId) {

    public enum Kind {
        USER,
        /** El usuario de la sesión; si no hay ninguna (una tarea en segundo plano), el sistema. */
        CURRENT_USER,
        SYSTEM
    }

    public static final AuditActor SYSTEM = new AuditActor(Kind.SYSTEM, null);
    public static final AuditActor CURRENT_USER = new AuditActor(Kind.CURRENT_USER, null);

    public AuditActor {
        Objects.requireNonNull(kind);
        if ((kind == Kind.USER) != (userId != null)) {
            throw new IllegalArgumentException("Solo un actor de tipo USER lleva id de usuario");
        }
    }

    public static AuditActor user(long userId) {
        return new AuditActor(Kind.USER, userId);
    }
}
