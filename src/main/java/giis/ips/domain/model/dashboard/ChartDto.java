package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gráfico de un KPI.
 *
 * @param unit    unidad de los valores de los puntos
 * @param columns solo en {@link ChartType#COLUMNS}: los tramos del periodo; los puntos son entonces las series
 * @param bucket  solo en {@link ChartType#COLUMNS}: lo que abarca cada columna
 */
public record ChartDto(
        ChartType type,
        KpiUnit unit,
        List<ChartPointDto> points,
        List<ChartColumnDto> columns,
        @Nullable TimeBucket bucket
) {

    public ChartDto(ChartType type, KpiUnit unit, List<ChartPointDto> points) {
        this(type, unit, points, List.of(), null);
    }

    /** Columnas apiladas: cada punto es una serie con su total y cada columna trae un valor por serie. */
    public static ChartDto columns(KpiUnit unit, List<ChartPointDto> series, TimeBucket bucket, List<ChartColumnDto> columns) {
        return new ChartDto(ChartType.COLUMNS, unit, series, columns, bucket);
    }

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

    /**
     * Largo (0-100) de la barra del punto: un porcentaje se dibuja sobre 100, como una barra de progreso; el resto,
     * respecto al mayor.
     */
    public double barPercent(ChartPointDto point) {
        return unit == KpiUnit.PERCENT ? Math.min(100, point.value().doubleValue()) : percentOfMax(point);
    }

    /**
     * Lo más grande que dibuja la gráfica: el mayor punto de las barras o el mayor total de una columna. Es su escala
     * propia; al comparar, las gráficas de un mismo KPI toman la mayor de todas para que no engañen.
     */
    public BigDecimal peak() {
        return type == ChartType.COLUMNS ? maxColumnTotal()
                : points.stream().map(ChartPointDto::value).reduce(BigDecimal.ZERO, BigDecimal::max);
    }

    /** Como {@link #barPercent(ChartPointDto)}, pero sobre una escala común; nula usa la propia. */
    public double barPercentOn(ChartPointDto point, @Nullable BigDecimal scale) {
        return unit == KpiUnit.PERCENT ? barPercent(point) : percent(point.value(), scale == null ? peak() : scale);
    }

    /** Como {@link #percentOfMaxColumn(ChartColumnDto)}, pero sobre una escala común; nula usa la propia. */
    public double percentOfColumnOn(ChartColumnDto column, @Nullable BigDecimal scale) {
        return percent(column.total(), scale == null ? maxColumnTotal() : scale);
    }

    /** Mayor total de una columna: marca la altura de la gráfica. */
    public BigDecimal maxColumnTotal() {
        return columns.stream().map(ChartColumnDto::total).reduce(BigDecimal.ZERO, BigDecimal::max);
    }

    /** Altura (0-100) de la columna respecto a la más alta. */
    public double percentOfMaxColumn(ChartColumnDto column) {
        return percent(column.total(), maxColumnTotal());
    }

    private static double percent(BigDecimal value, BigDecimal whole) {
        return whole.signum() == 0 ? 0 : value.doubleValue() * 100 / whole.doubleValue();
    }
}
