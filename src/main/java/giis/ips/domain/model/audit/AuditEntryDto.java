package giis.ips.domain.model.audit;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Una entrada del registro de auditoría, tal como la ve el auditor. Módulo y entidad son los guardados al registrarla.
 *
 * @param actorId   nulo si la hizo el sistema
 * @param actorName nombre y apellidos que tenía al hacerla; nulo si la hizo el sistema
 * @param details   datos de la acción ya como texto, en el orden en que se registraron
 */
public record AuditEntryDto(
        long id,
        LocalDateTime occurredAt,
        @Nullable Long actorId,
        @Nullable String actorName,
        List<ActorRole> actorRoles,
        AuditModule module,
        AuditAction action,
        AuditEntity entityType,
        @Nullable Long entityId,
        Map<String, String> details
) {
    public AuditEntryDto {
        actorRoles = List.copyOf(actorRoles);
        details = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(details));
    }

    public boolean bySystem() {
        return actorId == null;
    }

    /**
     * La misma entrada con otro nombre de quien la hizo, otro id de entidad y otros datos: para quitar los datos
     * personales. Se mantiene {@code actorId}, que dice si la hizo el sistema.
     */
    public AuditEntryDto withPersonalData(@Nullable String newActorName, @Nullable Long newEntityId,
                                          Map<String, String> newDetails) {
        return new AuditEntryDto(id, occurredAt, actorId, newActorName, actorRoles, module, action, entityType,
                newEntityId, newDetails);
    }
}
