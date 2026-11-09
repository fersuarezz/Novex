package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.TimeBucket;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.PassStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RevenueKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final DashboardFilter PISCINAS = new DashboardFilter(null, "POOL");

    private final PassStatsDao passStatsDao = mock(PassStatsDao.class);
    private final CourseStatsDao courseStatsDao = mock(CourseStatsDao.class);
    private final RevenueKpi kpi = new RevenueKpi(passStatsDao, courseStatsDao);

    @Test
    void laRecaudacionEsLaSumaDeBonosYCursosConElMismoFiltroYSuEvolucionPorDia() {
        when(passStatsDao.revenueByDay(OCTUBRE, PISCINAS)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 3), new BigDecimal("8.0000"),
                LocalDate.of(2026, 10, 31), new BigDecimal("52.0000")));
        when(courseStatsDao.collectedRevenueByDay(OCTUBRE, PISCINAS)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 1), new BigDecimal("60.00")));

        KpiDto resultado = kpi.compute(OCTUBRE, PISCINAS);

        assertEquals(List.of(
                        KpiMetricDto.euros("dashboard.metric.totalRevenue", new BigDecimal("120.00")),
                        KpiMetricDto.euros("dashboard.revenue.passes", new BigDecimal("60.00")),
                        KpiMetricDto.euros("dashboard.revenue.courses", new BigDecimal("60.00"))),
                resultado.metrics());
        assertEquals(ChartType.COLUMNS, resultado.chart().type());
        assertEquals(KpiUnit.EUR, resultado.chart().unit());
        assertEquals(TimeBucket.DAY, resultado.chart().bucket());
        assertEquals(List.of(
                ChartPointDto.translated("dashboard.revenue.passes", new BigDecimal("60.0000"), null),
                ChartPointDto.translated("dashboard.revenue.courses", new BigDecimal("60.00"), "/courses")),
                resultado.chart().points());
        assertEquals(31, resultado.chart().columns().size());
        assertEquals(List.of(BigDecimal.ZERO, new BigDecimal("60.00")), resultado.chart().columns().get(0).values());
        assertEquals(List.of(new BigDecimal("8.0000"), BigDecimal.ZERO), resultado.chart().columns().get(2).values());
    }
}
