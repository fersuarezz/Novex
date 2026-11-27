package giis.ips.domain.model.audit;

/**
 * Área de la aplicación a la que pertenece una acción auditada. El auditor filtra y exporta por módulo (por ejemplo,
 * solo lo económico) y el Excel lleva una hoja por cada uno.
 */
public enum AuditModule {
    /** Bonos, recibos, lotes y respuestas del banco. */
    ECONOMIC,
    BOOKINGS,
    COURSES,
    INCIDENTS,
    /** Instalaciones, tipos de instalación y mediciones de las piscinas. */
    FACILITIES,
    /** Empleados, jornadas, equipos y ausencias. */
    STAFF,
    /** La cuenta de los socios: alta, cambios en su perfil y baja. */
    CLIENTS,
    /** Lo que hace el propio auditor, como exportar el registro. */
    AUDIT
}
