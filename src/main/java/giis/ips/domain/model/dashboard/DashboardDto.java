package giis.ips.domain.model.dashboard;

import java.util.List;

/**
 * Dashboard ya calculado. Por petición del PO solo se consulta el periodo en curso (esta semana, este mes o
 * este año), así que no hay navegación entre periodos.
 */
public record DashboardDto(
        DashboardPeriod period,
        DateRange range,
        DashboardFilter filter,
        List<KpiDto> kpis
) {

    /** Los KPIs que aparecen en la rejilla de gráficas: los que solo tienen cifras, o han fallado, no están. */
    public List<KpiDto> kpisWithChart() {
        return kpis.stream().filter(kpi -> kpi.chart() != null).toList();
    }
}
