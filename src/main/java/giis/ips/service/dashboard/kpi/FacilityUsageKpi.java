package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.UsageStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Uso de las instalaciones: usos del periodo, su media por socio del club y el reparto por instalación. */
@Component
@RequiredArgsConstructor
public class FacilityUsageKpi implements KpiProvider {

    private final UsageStatsDao usageStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.FACILITY_USAGE;
    }

    /** Las reservas se hacen con bonos: sus usos son actividad de bonos. */
    @Override
    public DashboardActivity activity() {
        return DashboardActivity.PASSES;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        List<FacilityUsageDto> usage = usageStatsDao.bookingsByFacility(range, filter);
        long bookings = usage.stream().mapToLong(FacilityUsageDto::bookings).sum();
        long members = usageStatsDao.countActiveMembers();
        BigDecimal perMember = members == 0 ? null
                : BigDecimal.valueOf(bookings).divide(BigDecimal.valueOf(members), 1, RoundingMode.HALF_UP);
        List<ChartPointDto> points = Ranking.byValue(usage.stream()
                .map(facility -> ChartPointDto.literal(facility.facilityName(),
                        BigDecimal.valueOf(facility.bookings()), Paths.facility(facility.facilityId())))
                .toList());
        return new KpiDto(key(),
                List.of(KpiMetricDto.count("dashboard.metric.uses", bookings),
                        KpiMetricDto.count("dashboard.metric.usesPerMember", perMember)),
                new ChartDto(ChartType.BAR, KpiUnit.COUNT, points),
                Paths.FACILITIES);
    }
}
