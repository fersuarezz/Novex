package giis.ips.service.audit;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import jakarta.annotation.Nullable;

/**
 * Deja constancia de una acción en el registro de auditoría. Los servicios lo llaman después de hacer el cambio y
 * dentro de su misma transacción: si la acción se deshace, su entrada también, y si no se puede registrar, la acción
 * no se hace.
 */
public interface AuditLog {

    /**
     * @param entityId id de lo que cambia (el tipo lo da la acción); nulo si no tiene id numérico
     */
    void record(AuditActor actor, AuditAction action, @Nullable Long entityId, AuditDetails details);
}
