package giis.ips.domain.model.dashboard;

/**
 * Un elemento que se quiere calcular: qué parte del club ({@code filter}) y en qué días ({@code range}). Cada
 * elemento lleva su propio rango para poder comparar la misma instalación en periodos distintos.
 */
public record ComparisonRequest(DateRange range, DashboardFilter filter) {
}
