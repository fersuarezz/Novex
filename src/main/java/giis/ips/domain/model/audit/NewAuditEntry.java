package giis.ips.domain.model.audit;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Lo que se guarda de una acción. El actor va tal como era al hacerla: si luego cambia de nombre o de roles, la
 * entrada no cambia.
 *
 * @param actorId    nulo si la hizo el sistema
 * @param actorName  nombre y apellidos; nulo si la hizo el sistema
 * @param actorRoles sus roles, o solo {@link ActorRole#SYSTEM}
 */
public record NewAuditEntry(
        LocalDateTime occurredAt,
        @Nullable Long actorId,
        @Nullable String actorName,
        List<ActorRole> actorRoles,
        AuditAction action,
        @Nullable Long entityId,
        AuditDetails details
) {
}
