package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartColumnDto;
import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiUnit;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Monta gráficas de columnas apiladas a partir de series diarias: agrupa los días en los tramos del periodo (días o
 * meses, según {@link DateRange#bucket()}) y rellena con cero los tramos sin datos, para que el eje sea continuo.
 */
final class TimeSeriesChart {

    /**
     * @param byDay valor de cada día con datos; los días fuera del rango se ignoran
     * @param tone  color con significado, o nulo para el siguiente de la paleta de series
     */
    record Series(String labelKey, @Nullable String href, @Nullable ChartTone tone, Map<LocalDate, BigDecimal> byDay) {
    }

    private TimeSeriesChart() {
    }

    /** Las series se apilan en orden, la primera abajo. Cada punto de la leyenda lleva el total de su serie. */
    static ChartDto stacked(KpiUnit unit, DateRange range, List<Series> series) {
        List<ChartColumnDto> columns = range.split().stream()
                .map(part -> new ChartColumnDto(part, series.stream().map(s -> sumWithin(s.byDay(), part)).toList()))
                .toList();
        List<ChartPointDto> legend = series.stream()
                .map(s -> {
                    ChartPointDto point = ChartPointDto.translated(s.labelKey(), sumWithin(s.byDay(), range), s.href());
                    return s.tone() == null ? point : point.withTone(s.tone());
                })
                .toList();
        return ChartDto.columns(unit, legend, range.bucket(), columns);
    }

    private static BigDecimal sumWithin(Map<LocalDate, BigDecimal> byDay, DateRange range) {
        return byDay.entrySet().stream()
                .filter(day -> range.contains(day.getKey()))
                .map(Map.Entry::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
