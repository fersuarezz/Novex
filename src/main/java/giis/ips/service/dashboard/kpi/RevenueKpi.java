package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.PassStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Recaudación del club en el periodo: el total, lo que aportan bonos y cursos, y su evolución. Es la única tarjeta con
 * importes, para no repetirlos en las de bonos y cursos.
 */
@Component
@RequiredArgsConstructor
public class RevenueKpi implements KpiProvider {

    private final PassStatsDao passStatsDao;
    private final CourseStatsDao courseStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.REVENUE;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        ChartDto chart = TimeSeriesChart.stacked(KpiUnit.EUR, range, List.of(
                new TimeSeriesChart.Series("dashboard.revenue.passes", null, null,
                        passStatsDao.revenueByDay(range, filter)),
                new TimeSeriesChart.Series("dashboard.revenue.courses", Paths.COURSES, null,
                        courseStatsDao.collectedRevenueByDay(range, filter))));
        return new KpiDto(key(),
                List.of(KpiMetricDto.euros("dashboard.metric.totalRevenue", euros(chart.total())),
                        KpiMetricDto.euros("dashboard.revenue.passes", euros(chart.points().get(0).value())),
                        KpiMetricDto.euros("dashboard.revenue.courses", euros(chart.points().get(1).value()))),
                chart,
                null);
    }

    private static BigDecimal euros(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
