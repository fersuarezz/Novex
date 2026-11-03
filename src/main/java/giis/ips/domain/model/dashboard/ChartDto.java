package giis.ips.domain.model.dashboard;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gráfico de un KPI.
 *
 * @param unit unidad de los valores de los puntos
 */
public record ChartDto(
        ChartType type,
        KpiUnit unit,
        List<ChartPointDto> points
) {

    /** Sin puntos o con todos a cero no hay nada que dibujar; la vista muestra un estado vacío. */
    public boolean isEmpty() {
        return points.stream().allMatch(point -> point.value().signum() == 0);
    }

    public BigDecimal total() {
        return points.stream().map(ChartPointDto::value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Porcentaje (0-100) que el punto supone sobre el total, para gráficos de sectores. */
    public double percentOfTotal(ChartPointDto point) {
        return percent(point.value(), total());
    }

    /** Porcentaje (0-100) del punto respecto al mayor, para escalar las barras. */
    public double percentOfMax(ChartPointDto point) {
        BigDecimal max = points.stream().map(ChartPointDto::value).reduce(BigDecimal.ZERO, BigDecimal::max);
        return percent(point.value(), max);
    }

    private static double percent(BigDecimal value, BigDecimal whole) {
        return whole.signum() == 0 ? 0 : value.doubleValue() * 100 / whole.doubleValue();
    }
}
