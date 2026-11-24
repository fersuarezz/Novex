package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.util.List;

/**
 * Dashboard ya calculado. Se consulta el periodo en curso (esta semana, este mes o este año) o, desde la HU 36857,
 * cualquier rango de fechas: en ese caso {@code period} es nulo y solo importa {@code range}.
 */
public record DashboardDto(
        @Nullable DashboardPeriod period,
        DateRange range,
        DashboardFilter filter,
        List<KpiDto> kpis
) {

    /** Los KPIs que aparecen en la rejilla de gráficas: los que solo tienen cifras, o han fallado, no están. */
    public List<KpiDto> kpisWithChart() {
        return kpis.stream().filter(kpi -> kpi.chart() != null).toList();
    }
}
