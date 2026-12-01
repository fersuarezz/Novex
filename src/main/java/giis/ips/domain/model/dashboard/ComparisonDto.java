package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Varios elementos del club calculados para verlos uno junto a otro. Cada uno trae su propio rango de fechas.
 */
public record ComparisonDto(List<ComparedSeriesDto> series) {

    /** Se comparan como mucho 6 elementos: son los colores distintos que tiene la paleta de las gráficas. */
    public static final int MAX_SERIES = 6;
    /** Comparar es poner al menos dos elementos frente a frente. */
    public static final int MIN_SERIES = 2;
    /** Al explorar se cruzan dos dimensiones de hasta {@link #MAX_SERIES} elementos cada una. */
    public static final int MAX_CELLS = MAX_SERIES * MAX_SERIES;

    /** El rango que comparten todos los elementos, o nulo si alguno tiene otro (se comparan periodos). */
    @Nullable
    public DateRange commonRange() {
        DateRange first = series.isEmpty() ? null : series.get(0).range();
        return series.stream().allMatch(s -> s.range().equals(first)) ? first : null;
    }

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

    /**
     * La escala que comparten las gráficas de barras o de columnas de un KPI: la mayor de todas. Con cada una a su
     * escala, una serie pequeña parecería tan grande como una enorme. Las barras repartidas (un reparto sobre el
     * total) y los porcentajes ya tienen una escala común.
     */
    public BigDecimal sharedScale(KpiKey key) {
        return series.stream().map(s -> s.kpi(key)).filter(kpi -> kpi != null && kpi.chart() != null)
                .map(KpiDto::chart).filter(chart -> chart.type() != ChartType.SEGMENTED)
                .map(ChartDto::peak).reduce(BigDecimal.ZERO, BigDecimal::max);
    }
}
