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
    RECEIPT_RECLAIMED(AuditModule.ECONOMIC, AuditEntity.RECEIPT),
    RECEIPT_REISSUED(AuditModule.ECONOMIC, AuditEntity.RECEIPT),
    /** Automática: pasado el plazo, se borra el nombre y NIF que conservan los recibos de socios dados de baja. */
    PAYER_DATA_PURGED(AuditModule.ECONOMIC, AuditEntity.RECEIPT),
    RENTAL_CREATED(AuditModule.ECONOMIC, AuditEntity.RENTAL),
    RENTAL_DEPOSIT_RESOLVED(AuditModule.ECONOMIC, AuditEntity.RENTAL),
    /** Automática: una orden de reparación cancela el alquiler y se devuelve a la empresa lo que pagó. */
    RENTAL_CANCELLED_BY_REPAIR(AuditModule.ECONOMIC, AuditEntity.RENTAL),

    BOOKING_CREATED(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** Automática: al crear un curso se cancelan las reservas que coinciden con sus sesiones. */
    BOOKING_CANCELLED_BY_COURSE(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    BOOKING_CANCELLED(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** En grupo: sin quien la pide no se llega al aforo mínimo, así que la reserva sigue hasta que cancele el resto. */
    BOOKING_CANCEL_REQUESTED(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** Automática: al cancelar el último del grupo se cancelan las reservas de quienes lo habían pedido antes. */
    BOOKING_CANCELLED_BY_GROUP(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** Automática: al abrir o ampliar una orden de reparación se cancelan las reservas de ese periodo. */
    BOOKING_CANCELLED_BY_REPAIR(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** Automática: al alquilar una instalación a una empresa se cancelan las reservas de ese día. */
    BOOKING_CANCELLED_BY_RENTAL(AuditModule.BOOKINGS, AuditEntity.BOOKING),
    /** Automática: por cancelar demasiadas veces, el socio no puede cancelar durante un tiempo. */
    BOOKING_CANCELLATIONS_BLOCKED(AuditModule.BOOKINGS, AuditEntity.CLIENT),

    COURSE_CREATED(AuditModule.COURSES, AuditEntity.COURSE),
    COURSE_ENROLLED(AuditModule.COURSES, AuditEntity.COURSE),
    COURSE_UNSUBSCRIBED(AuditModule.COURSES, AuditEntity.COURSE),
    /** Automática: al darse de baja alguien con plaza, entra el primero de la lista de espera. */
    COURSE_WAITLIST_PROMOTED(AuditModule.COURSES, AuditEntity.COURSE),

    TICKET_REPORTED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    REPAIR_ORDER_OPENED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    REPAIR_ORDER_EXTENDED(AuditModule.INCIDENTS, AuditEntity.TICKET),
    /** Solo el cierre a mano: al llegar a su fin estimado la orden termina sola, sin cambiar ningún dato. */
    REPAIR_ORDER_CLOSED(AuditModule.INCIDENTS, AuditEntity.TICKET),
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
    EMPLOYEE_PASSWORD_RESET(AuditModule.STAFF, AuditEntity.EMPLOYEE),
    WORKDAY_DELETED(AuditModule.STAFF, AuditEntity.WORKDAY),
    TEAM_CREATED(AuditModule.STAFF, AuditEntity.TEAM),
    ABSENCE_REQUESTED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    ABSENCE_CANCELLED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    ABSENCE_APPROVED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    ABSENCE_REJECTED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),
    /** Automática: al aprobar una ausencia se deniegan las de los compañeros que dejan el equipo sin cubrir. */
    ABSENCE_AUTO_REJECTED(AuditModule.STAFF, AuditEntity.ABSENCE_REQUEST),

    // La cuenta del socio: sus datos personales no se copian al registro, que no se puede borrar
    CLIENT_REGISTERED(AuditModule.CLIENTS, AuditEntity.CLIENT),
    CLIENT_PROFILE_UPDATED(AuditModule.CLIENTS, AuditEntity.CLIENT),
    CLIENT_ACCOUNT_DELETED(AuditModule.CLIENTS, AuditEntity.CLIENT),

    AUDIT_LOG_EXPORTED(AuditModule.AUDIT, AuditEntity.AUDIT_LOG),
    AUDITOR_ACCOUNT_CREATED(AuditModule.AUDIT, AuditEntity.AUDITOR),
    AUDITOR_ACCOUNT_UPDATED(AuditModule.AUDIT, AuditEntity.AUDITOR),
    AUDITOR_PASSWORD_RESET(AuditModule.AUDIT, AuditEntity.AUDITOR),
    AUDITOR_ACCOUNT_DELETED(AuditModule.AUDIT, AuditEntity.AUDITOR);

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
