package giis.ips.domain.model.audit;

/** Tipo de lo que cambia una acción auditada; junto con su id, identifica qué se tocó. */
public enum AuditEntity {
    PAYMENT,
    RECEIPT,
    RECEIPT_BATCH,
    BOOKING,
    COURSE,
    TICKET,
    FACILITY,
    FACILITY_TYPE,
    POOL_MEASUREMENT,
    EMPLOYEE,
    WORKDAY,
    TEAM,
    ABSENCE_REQUEST,
    CLIENT,
    AUDIT_LOG,
    AUDITOR,
    RENTAL
}
