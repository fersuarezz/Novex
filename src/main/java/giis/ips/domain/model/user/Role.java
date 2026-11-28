package giis.ips.domain.model.user;

public enum Role {
    ADMIN, EMPLOYEE, CLIENT,
    /** Auditor externo: solo consulta el registro de auditoría y sus resúmenes. */
    AUDITOR
}
