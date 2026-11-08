package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartType;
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
import java.util.List;

/** Recaudación total del club en el periodo, repartida entre bonos y cursos. */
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
        BigDecimal passes = passStatsDao.salesIn(range, filter).revenue();
        BigDecimal courses = courseStatsDao.collectedRevenue(range, filter);
        return new KpiDto(key(),
                List.of(KpiMetricDto.euros("dashboard.metric.totalRevenue", passes.add(courses))),
                new ChartDto(ChartType.DOUGHNUT, KpiUnit.EUR, List.of(
                        ChartPointDto.translated("dashboard.revenue.passes", passes, null),
                        ChartPointDto.translated("dashboard.revenue.courses", courses, Paths.COURSES))),
                null);
    }
}
