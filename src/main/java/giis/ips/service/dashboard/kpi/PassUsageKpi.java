package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.PassUsageDto;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.PassStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Lo que aportan los bonos a una instalación concreta. Un bono se compra para un tipo de instalación y se gasta en
 * cualquiera de ellas, así que por instalación no hay ventas: hay usos, y cada uno vale lo que se pagó por su bono
 * entre los usos que tenía. Sustituye a {@link PassSalesKpi} cuando se filtra por una instalación; el total de lo
 * recaudado sale en {@link RevenueKpi}.
 */
@Component
@RequiredArgsConstructor
public class PassUsageKpi implements KpiProvider {

    private final PassStatsDao passStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.PASS_USES;
    }

    @Override
    public DashboardActivity activity() {
        return DashboardActivity.PASSES;
    }

    @Override
    public boolean appliesTo(DashboardFilter filter) {
        return KpiProvider.super.appliesTo(filter) && filter.facilityId() != null;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        PassUsageDto usage = passStatsDao.usageIn(range, filter.facilityId());
        BigDecimal average = usage.uses() == 0 ? null
                : usage.revenue().divide(BigDecimal.valueOf(usage.uses()), 2, RoundingMode.HALF_UP);
        return new KpiDto(key(),
                List.of(KpiMetricDto.euros("dashboard.metric.averagePerUse", average),
                        KpiMetricDto.count("dashboard.metric.passesUsed", usage.passes())),
                null,
                null);
    }
}
