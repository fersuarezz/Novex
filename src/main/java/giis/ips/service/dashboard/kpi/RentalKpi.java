package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.RentalDepositDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.RentalStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RentalKpi implements KpiProvider {

    private enum Segment {
        WAITING("dashboard.deposit.waiting", ChartTone.PRIMARY),
        PENDING("rental.deposit.PENDING", ChartTone.WARNING),
        RETURNED("dashboard.deposit.returned", ChartTone.SUCCESS),
        DEDUCTED("dashboard.deposit.deducted", ChartTone.DANGER);

        private final String labelKey;
        private final ChartTone tone;

        Segment(String labelKey, ChartTone tone) {
            this.labelKey = labelKey;
            this.tone = tone;
        }
    }

    private final RentalStatsDao rentalStatsDao;
    private final Clock clock;

    @Override
    public KpiKey key() {
        return KpiKey.RENTALS;
    }

    @Override
    public boolean appliesTo(DashboardFilter filter) {
        return filter.activity() == null;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        LocalDate today = LocalDate.now(clock);
        List<RentalDepositDto> rentals = rentalStatsDao.depositsIn(range, filter);
        Map<Segment, BigDecimal> bySegment = depositsBySegment(rentals, today);

        List<ChartPointDto> points = Arrays.stream(Segment.values())
                .map(segment -> ChartPointDto.translated(segment.labelKey, bySegment.get(segment), Paths.RENTALS)
                        .withTone(segment.tone))
                .toList();
        BigDecimal income = sum(rentalStatsDao.incomeByDay(range, filter, today).values());
        BigDecimal collected = sum(bySegment.values());
        BigDecimal unreviewed = bySegment.get(Segment.WAITING).add(bySegment.get(Segment.PENDING));

        return new KpiDto(key(),
                List.of(KpiMetricDto.count("dashboard.metric.rentalsConfirmed", rentals.stream()
                                .filter(rental -> rental.status() == RentalStatus.ACTIVE).count()),
                        KpiMetricDto.euros("dashboard.metric.rentalIncome", income),
                        KpiMetricDto.euros("dashboard.metric.depositsCollected", collected),
                        KpiMetricDto.euros("dashboard.metric.depositsUnreviewed", unreviewed)),
                new ChartDto(ChartType.SEGMENTED, KpiUnit.EUR, points),
                Paths.RENTALS);
    }

    private static BigDecimal sum(Collection<BigDecimal> amounts) {
        return amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Map<Segment, BigDecimal> depositsBySegment(List<RentalDepositDto> rentals, LocalDate today) {
        Map<Segment, BigDecimal> bySegment = new EnumMap<>(Segment.class);
        Arrays.stream(Segment.values()).forEach(segment -> bySegment.put(segment, BigDecimal.ZERO));
        for (RentalDepositDto rental : rentals) {
            switch (rental.depositStatus(today)) {
                case WAITING -> bySegment.merge(Segment.WAITING, rental.deposit(), BigDecimal::add);
                case PENDING -> bySegment.merge(Segment.PENDING, rental.deposit(), BigDecimal::add);
                case RESOLVED -> {
                    bySegment.merge(Segment.RETURNED, rental.deposit().subtract(rental.deduction()), BigDecimal::add);
                    bySegment.merge(Segment.DEDUCTED, rental.deduction(), BigDecimal::add);
                }
                case NONE -> {
                }
            }
        }
        return bySegment;
    }
}
