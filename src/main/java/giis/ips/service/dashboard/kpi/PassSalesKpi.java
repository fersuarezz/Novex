package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.PassStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Bonos vendidos en el periodo. El tipo de bono es el tipo de instalación en el que se puede usar. Lo recaudado sale
 * en {@link RevenueKpi}.
 * TODO: la vista de bonos de la HU 35914 ({@code /passes}) es solo para clientes; si se hace una para el administrador,
 * enlazar a ella en lugar de a las instalaciones del tipo.
 */
@Component
@RequiredArgsConstructor
public class PassSalesKpi implements KpiProvider {

    private final PassStatsDao passStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.PASS_SALES;
    }

    @Override
    public DashboardActivity activity() {
        return DashboardActivity.PASSES;
    }

    /** Un bono se vende por tipo de instalación, no por instalación: para una concreta sale {@link PassUsageKpi}. */
    @Override
    public boolean appliesTo(DashboardFilter filter) {
        return KpiProvider.super.appliesTo(filter) && filter.facilityId() == null;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        PassSalesDto sales = passStatsDao.salesIn(range, filter);
        List<ChartPointDto> points = Ranking.byValue(passStatsDao.passesByFacilityType(range, filter).entrySet().stream()
                .map(byType -> ChartPointDto.translated("facility." + byType.getKey(), byType.getKey(),
                        BigDecimal.valueOf(byType.getValue()), Paths.facilitiesOfType(byType.getKey())))
                .toList());
        return new KpiDto(key(),
                List.of(KpiMetricDto.count("dashboard.metric.passesSold", sales.passes()),
                        KpiMetricDto.count("dashboard.metric.purchases", sales.purchases())),
                new ChartDto(ChartType.BAR, KpiUnit.COUNT, points),
                null);
    }
}
