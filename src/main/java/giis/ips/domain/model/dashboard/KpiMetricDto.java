package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

/**
 * Cifra de un KPI. Se crea con las fábricas de cada unidad, que saben cómo guardar el valor para que la vista
 * lo formatee.
 *
 * @param value nulo si no se puede calcular (por ejemplo, una media sin datos); la vista muestra una raya
 */
public record KpiMetricDto(
        String labelKey,
        @Nullable BigDecimal value,
        KpiUnit unit
) {

    private static final BigDecimal SECONDS_PER_MINUTE = BigDecimal.valueOf(60);

    public static KpiMetricDto count(String labelKey, long value) {
        return new KpiMetricDto(labelKey, BigDecimal.valueOf(value), KpiUnit.COUNT);
    }

    /** Cantidad no entera, como una media. */
    public static KpiMetricDto count(String labelKey, @Nullable BigDecimal value) {
        return new KpiMetricDto(labelKey, value, KpiUnit.COUNT);
    }

    public static KpiMetricDto euros(String labelKey, BigDecimal value) {
        return new KpiMetricDto(labelKey, value, KpiUnit.EUR);
    }

    /** Porcentaje entero de {@code part} sobre {@code total}; sin total (0) no se puede calcular. */
    public static KpiMetricDto percent(String labelKey, long part, long total) {
        return new KpiMetricDto(labelKey, percentOf(part, total), KpiUnit.PERCENT);
    }

    /** Porcentaje entero de {@code part} sobre {@code total}, o nulo si no hay total. */
    @Nullable
    public static BigDecimal percentOf(long part, long total) {
        return total == 0 ? null
                : BigDecimal.valueOf(part * 100).divide(BigDecimal.valueOf(total), 0, RoundingMode.HALF_UP);
    }

    /** Se guarda en minutos enteros, redondeando los segundos. */
    public static KpiMetricDto duration(String labelKey, @Nullable Duration value) {
        BigDecimal minutes = value == null ? null
                : BigDecimal.valueOf(value.toSeconds()).divide(SECONDS_PER_MINUTE, 0, RoundingMode.HALF_UP);
        return new KpiMetricDto(labelKey, minutes, KpiUnit.DURATION);
    }
}
