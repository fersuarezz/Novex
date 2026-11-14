package giis.ips.domain.model.dashboard;

import java.util.Comparator;
import java.util.List;

/**
 * Varios elementos del club calculados sobre el mismo rango de fechas para verlos uno junto a otro.
 */
public record ComparisonDto(
        DateRange range,
        List<ComparedSeriesDto> series
) {

    /** Se comparan como mucho 6 elementos: son los colores distintos que tiene la paleta de las gráficas. */
    public static final int MAX_SERIES = 6;
    /** Comparar es poner al menos dos elementos frente a frente. */
    public static final int MIN_SERIES = 2;

    /** Los KPIs que tiene algún elemento, en el orden del dashboard normal. */
    public List<KpiKey> kpiKeys() {
        return series.stream().flatMap(s -> s.kpis().stream()).map(KpiDto::key)
                .distinct().sorted(Comparator.naturalOrder()).toList();
    }

    /** Las claves de las etiquetas de las cifras del KPI, tomadas del primer elemento que lo tenga. */
    public List<String> metricLabelKeys(KpiKey key) {
        return series.stream().map(s -> s.kpi(key)).filter(kpi -> kpi != null && !kpi.unavailable()).findFirst()
                .map(kpi -> kpi.metrics().stream().map(KpiMetricDto::labelKey).toList())
                .orElse(List.of());
    }

    /** Los KPIs con gráfica, para la rejilla de gráficas. */
    public List<KpiKey> kpiKeysWithChart() {
        return kpiKeys().stream().filter(key -> series.stream()
                .map(s -> s.kpi(key)).anyMatch(kpi -> kpi != null && kpi.chart() != null)).toList();
    }
}
