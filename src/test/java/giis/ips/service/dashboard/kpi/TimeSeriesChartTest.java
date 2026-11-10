package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartColumnDto;
import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.TimeBucket;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TimeSeriesChartTest {

    private static final BigDecimal UNO = BigDecimal.ONE;
    private static final BigDecimal DOS = BigDecimal.valueOf(2);
    private static final BigDecimal CERO = BigDecimal.ZERO;

    @Test
    void enUnaSemanaHayUnaColumnaPorDiaYLosDiasSinDatosValenCero() {
        DateRange lunesAMiercoles = new DateRange(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 14));

        ChartDto chart = TimeSeriesChart.stacked(KpiUnit.COUNT, lunesAMiercoles, List.of(
                new TimeSeriesChart.Series("a", null, null, Map.of(LocalDate.of(2026, 10, 12), UNO)),
                new TimeSeriesChart.Series("b", "/b", ChartTone.NEUTRAL, Map.of(LocalDate.of(2026, 10, 14), DOS))));

        assertEquals(TimeBucket.DAY, chart.bucket());
        assertEquals(List.of(
                        new ChartColumnDto(new DateRange(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 12)), List.of(UNO, CERO)),
                        new ChartColumnDto(new DateRange(LocalDate.of(2026, 10, 13), LocalDate.of(2026, 10, 13)), List.of(CERO, CERO)),
                        new ChartColumnDto(new DateRange(LocalDate.of(2026, 10, 14), LocalDate.of(2026, 10, 14)), List.of(CERO, DOS))),
                chart.columns());
    }

    @Test
    void laLeyendaLlevaElTotalDeCadaSerieConSuEnlaceYSuTono() {
        DateRange octubre = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        ChartDto chart = TimeSeriesChart.stacked(KpiUnit.COUNT, octubre, List.of(
                new TimeSeriesChart.Series("a", null, null, Map.of(LocalDate.of(2026, 10, 1), UNO, LocalDate.of(2026, 10, 31), DOS)),
                new TimeSeriesChart.Series("b", "/b", ChartTone.NEUTRAL, Map.of())));

        assertEquals(BigDecimal.valueOf(3), chart.points().get(0).value());
        assertNull(chart.points().get(0).tone());
        assertEquals(CERO, chart.points().get(1).value());
        assertEquals("/b", chart.points().get(1).href());
        assertEquals(ChartTone.NEUTRAL, chart.points().get(1).tone());
    }

    @Test
    void enUnAnioLosDiasSeAgrupanPorMesesHastaHoyEIgnoraLosDeFuera() {
        DateRange anioHastaHoy = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 10));

        ChartDto chart = TimeSeriesChart.stacked(KpiUnit.EUR, anioHastaHoy, List.of(
                new TimeSeriesChart.Series("a", null, null, Map.of(
                        LocalDate.of(2026, 1, 5), UNO,
                        LocalDate.of(2026, 1, 31), DOS,
                        LocalDate.of(2026, 3, 10), UNO,
                        LocalDate.of(2026, 3, 11), DOS))));

        assertEquals(TimeBucket.MONTH, chart.bucket());
        assertEquals(List.of(
                        new ChartColumnDto(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)), List.of(BigDecimal.valueOf(3))),
                        new ChartColumnDto(new DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)), List.of(CERO)),
                        new ChartColumnDto(new DateRange(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 10)), List.of(UNO))),
                chart.columns());
        assertEquals(BigDecimal.valueOf(4), chart.points().get(0).value());
    }
}
