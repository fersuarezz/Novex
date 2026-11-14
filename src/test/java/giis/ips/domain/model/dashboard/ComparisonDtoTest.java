package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ComparisonDtoTest {

    private static final DateRange RANGO = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final ChartDto GRAFICA = new ChartDto(ChartType.BAR, KpiUnit.COUNT,
            List.of(ChartPointDto.literal("x", BigDecimal.ONE, null)));

    private static KpiDto kpi(KpiKey key, ChartDto chart, KpiMetricDto... metrics) {
        return new KpiDto(key, List.of(metrics), chart, null);
    }

    private final ComparedSeriesDto bonos = new ComparedSeriesDto(
            new DashboardFilter(null, null, DashboardActivity.PASSES),
            List.of(kpi(KpiKey.PASS_SALES, GRAFICA, KpiMetricDto.count("m.sold", 7), KpiMetricDto.count("m.purchases", 3)),
                    kpi(KpiKey.REVENUE, null, KpiMetricDto.euros("m.total", BigDecimal.TEN))));
    private final ComparedSeriesDto cursillos = new ComparedSeriesDto(
            new DashboardFilter(null, null, DashboardActivity.COURSES),
            List.of(kpi(KpiKey.COURSES, null, KpiMetricDto.count("m.occupancy", 2)),
                    kpi(KpiKey.REVENUE, null, KpiMetricDto.euros("m.total", BigDecimal.ONE))));
    private final ComparisonDto comparacion = new ComparisonDto(RANGO, List.of(cursillos, bonos));

    @Test
    void losKpisSonLosDeAlgunElementoEnElOrdenDelDashboard() {
        assertEquals(List.of(KpiKey.REVENUE, KpiKey.PASS_SALES, KpiKey.COURSES), comparacion.kpiKeys());
    }

    @Test
    void lasCifrasDeUnKpiSeRotulanConLasDelPrimerElementoQueLoTiene() {
        assertEquals(List.of("m.sold", "m.purchases"), comparacion.metricLabelKeys(KpiKey.PASS_SALES));
        assertEquals(List.of("m.total"), comparacion.metricLabelKeys(KpiKey.REVENUE));
    }

    @Test
    void soloSeDibujanLasGraficasDeLosKpisQueLaTienen() {
        assertEquals(List.of(KpiKey.PASS_SALES), comparacion.kpiKeysWithChart());
    }

    @Test
    void unKpiQueNoLeAplicaAUnElementoNoTieneCifraNiTarjeta() {
        assertNull(cursillos.kpi(KpiKey.PASS_SALES));
        assertNull(cursillos.metric(KpiKey.PASS_SALES, "m.sold"));
        assertNull(bonos.metric(KpiKey.PASS_SALES, "otra"));
        assertEquals(7, bonos.metric(KpiKey.PASS_SALES, "m.sold").value().intValue());
    }
}
