package giis.ips.domain.model.dashboard;

/**
 * Identifica cada KPI del dashboard. El orden de declaración es el orden en que se muestran.
 * Los textos salen de los ficheros de mensajes: {@code dashboard.kpi.<KEY>.title} para su tarjeta de cifras y,
 * si tiene gráfica, {@code dashboard.kpi.<KEY>.chart} para la tarjeta de la gráfica.
 */
public enum KpiKey {
    REVENUE,
    PASS_SALES,
    /** Los bonos de una instalación concreta: no se venden en ella, se gastan. */
    PASS_USES,
    COURSES,
    RENTALS,
    FACILITY_USAGE,
    INCIDENT_STATUS,
    INCIDENT_RESOLUTION_TIME
}
