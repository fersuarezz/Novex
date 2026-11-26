package giis.ips.domain.model.ticket.event;

public enum TicketEventType {
    CREATED, STATUS_CHANGED, ASSIGNED, COMMENTED, REPORTED, CLOSED,
    REPAIR_OPENED, REPAIR_EXTENDED, REPAIR_CLOSED,
    /** No se guarda: se calcula de la orden al llegar su inicio. */
    REPAIR_STARTED,
    /** No se guarda: se calcula de la orden al llegar su fin estimado sin haberla cerrado a mano antes. */
    REPAIR_FINISHED
}
