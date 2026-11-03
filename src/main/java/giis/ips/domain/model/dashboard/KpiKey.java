package giis.ips.domain.model.dashboard;

/**
 * Identifica cada KPI del dashboard. El orden de declaración es el orden en que se muestran.
 * Los textos salen de {@code dashboard.kpi.<KEY>.title} en los ficheros de mensajes.
 */
public enum KpiKey {
    REVENUE,
    PASS_SALES,
    COURSES,
    FACILITY_USAGE,
    INCIDENT_STATUS,
    INCIDENT_RESOLUTION_TIME
}
