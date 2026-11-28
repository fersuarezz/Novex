package giis.ips.domain.model.audit;

import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * Criterios para buscar en el registro de auditoría. Un campo nulo no filtra.
 *
 * @param from    primer día (incluido)
 * @param to      último día (incluido)
 * @param actorId usuario que hizo la acción
 * @param role    rol que tenía al hacerla; {@link ActorRole#SYSTEM} para las automáticas
 * @param module  área de la aplicación
 * @param action  acción concreta; si no es del módulo elegido, no hay resultados
 */
public record AuditFilter(
        @Nullable LocalDate from,
        @Nullable LocalDate to,
        @Nullable Long actorId,
        @Nullable ActorRole role,
        @Nullable AuditModule module,
        @Nullable AuditAction action
) {
    public static final AuditFilter NONE = new AuditFilter(null, null, null, null, null, null);

    public AuditFilter {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("El rango acaba antes de empezar");
        }
    }

    public AuditFilter withModule(@Nullable AuditModule newModule) {
        return new AuditFilter(from, to, actorId, role, newModule, action);
    }
}
