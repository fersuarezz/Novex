package giis.ips.domain.model.audit;

import java.util.Arrays;
import java.util.List;

/**
 * Acciones que quedan en el registro de auditoría: las que cambian datos. Consultar pantallas no se registra. Cada una
 * pertenece a un módulo y actúa sobre un tipo de entidad; su texto es {@code audit.action.<NOMBRE>}.
 */
public enum AuditAction {

    PASSES_PURCHASED(AuditModule.ECONOMIC, AuditEntity.PAYMENT),
    RECEIPT_GENERATED(AuditModule.ECONOMIC, AuditEntity.RECEIPT),
    RECEIPT_BATCH_EXPORTED(AuditModule.ECONOMIC, AuditEntity.RECEIPT_BATCH),
    BANK_RESPONSE_REGISTERED(AuditModule.ECONOMIC, AuditEntity.RECEIPT_BATCH),

    BOOKING_CREATED(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** Automática: al crear un curso se cancelan las reservas que coinciden con sus sesiones. */
    BOOKING_CANCELLED_BY_COURSE(AuditModule.BOOKINGS, AuditEntity.BOOKING),

    COURSE_CREATED(AuditModule.COURSES, AuditEntity.COURSE),
    COURSE_ENROLLED(AuditModule.COURSES, AuditEntity.COURSE),
    COURSE_UNSUBSCRIBED(AuditModule.COURSES, AuditEntity.COURSE),
    /** Automática: al darse de baja alguien con plaza, entra el primero de la lista de espera. */
    COURSE_WAITLIST_PROMOTED(AuditModule.COURSES, AuditEntity.COURSE),

    TICKET_REPORTED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    /** Automática: la aplicación asigna o reasigna la incidencia a un empleado de turno. */
    TICKET_ASSIGNED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    TICKET_COMMENTED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    TICKET_INFO_REQUESTED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    TICKET_CLOSED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    TICKET_REASSIGNED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    TICKET_STATUS_CHANGED(AuditModule.INCIDENTS, AuditEntity.TICKET),

    FACILITY_TYPE_CREATED(AuditModule.FACILITIES, AuditEntity.FACILITY_TYPE),
    FACILITY_CREATED(AuditModule.FACILITIES, AuditEntity.FACILITY),
    POOL_MEASURED(AuditModule.FACILITIES, AuditEntity.POOL_MEASUREMENT),

    EMPLOYEE_CREATED(AuditModule.STAFF, AuditEntity.EMPLOYEE),
    EMPLOYEE_UPDATED(AuditModule.STAFF, AuditEntity.EMPLOYEE),
    EMPLOYEE_DEACTIVATED(AuditModule.STAFF, AuditEntity.EMPLOYEE),
    WORKDAY_DELETED(AuditModule.STAFF, AuditEntity.WORKDAY),
    TEAM_CREATED(AuditModule.STAFF, AuditEntity.TEAM),
    ABSENCE_REQUESTED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    ABSENCE_CANCELLED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    ABSENCE_APPROVED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    ABSENCE_REJECTED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    /** Automática: al aprobar una ausencia se deniegan las de los compañeros que dejan el equipo sin cubrir. */
    ABSENCE_AUTO_REJECTED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),

    AUDIT_LOG_EXPORTED(AuditModule.AUDIT, AuditEntity.AUDIT_LOG);

    private final AuditModule module;
    private final AuditEntity entity;

    AuditAction(AuditModule module, AuditEntity entity) {
        this.module = module;
        this.entity = entity;
    }

    public AuditModule module() {
        return module;
    }

    public AuditEntity entity() {
        return entity;
    }

    /** Las acciones del módulo, en el orden en que se declaran. */
    public static List<AuditAction> of(AuditModule module) {
        return Arrays.stream(values()).filter(action -> action.module == module).toList();
    }
}
