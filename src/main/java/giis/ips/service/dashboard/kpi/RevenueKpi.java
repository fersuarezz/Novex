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

import java.math.RoundingMode;
import java.util.List;

/**
 * Recaudación total del club en el periodo y su evolución, repartida entre bonos y cursos. La leyenda de la gráfica
 * lleva el total de cada origen.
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
                List.of(KpiMetricDto.euros("dashboard.metric.totalRevenue", chart.total().setScale(2, RoundingMode.HALF_UP))),
                chart,
                null);
    }
}
