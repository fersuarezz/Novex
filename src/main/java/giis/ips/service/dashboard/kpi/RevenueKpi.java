package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.PassStatsDao;
import giis.ips.service.dashboard.RentalStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Recaudación del club en el periodo: el total, lo que aportan bonos, cursos y alquileres a empresas, y su evolución.
 * Los alquileres no son una actividad por la que se pueda filtrar: solo aparecen sin filtro de actividad. Las tarjetas de bonos
 * y cursos no repiten lo recaudado. Los bonos cuentan el día de su compra, salvo en una
 * instalación concreta, donde cuentan por uso (ver {@link PassStatsDao#usageIn}).
 */
@Component
@RequiredArgsConstructor
public class RevenueKpi implements KpiProvider {

    private static final String PASSES = "dashboard.revenue.passes";
    private static final String PASSES_BY_USE = "dashboard.revenue.passesByUse";
    private static final String COURSES = "dashboard.revenue.courses";
    private static final String RENTALS = "dashboard.revenue.rentals";

    private final PassStatsDao passStatsDao;
    private final CourseStatsDao courseStatsDao;
    private final RentalStatsDao rentalStatsDao;
    private final Clock clock;

    @Override
    public KpiKey key() {
        return KpiKey.REVENUE;
    }

    /** Filtrando por actividad solo se suma la elegida, y el total ya es su parte: no se desglosa. */
    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        List<TimeSeriesChart.Series> series = new ArrayList<>();
        if (filter.includes(DashboardActivity.PASSES)) {
            // En una instalación concreta los bonos no se venden, se gastan: cuenta lo que valen los usos, el día de cada uso
            series.add(filter.facilityId() == null
                    ? new TimeSeriesChart.Series(PASSES, null, ChartTone.PASSES, passStatsDao.revenueByDay(range, filter))
                    : new TimeSeriesChart.Series(PASSES_BY_USE, null, ChartTone.PASSES,
                            passStatsDao.usageRevenueByDay(range, filter.facilityId())));
        }
        if (filter.includes(DashboardActivity.COURSES)) {
            series.add(new TimeSeriesChart.Series(COURSES, Paths.COURSES, ChartTone.COURSES,
                    courseStatsDao.collectedRevenueByDay(range, filter)));
        }
        if (filter.activity() == null) {
            series.add(new TimeSeriesChart.Series(RENTALS, null, ChartTone.RENTALS, rentalRevenueByDay(range, filter)));
        }
        ChartDto chart = TimeSeriesChart.stacked(KpiUnit.EUR, range, series);

        List<KpiMetricDto> metrics = new ArrayList<>();
        metrics.add(KpiMetricDto.euros("dashboard.metric.totalRevenue", euros(chart.total())));
        if (series.size() > 1) {
            chart.points().forEach(point -> metrics.add(KpiMetricDto.euros(point.labelKey(), euros(point.value()))));
        }
        return new KpiDto(key(), metrics, chart, null);
    }

    private Map<LocalDate, BigDecimal> rentalRevenueByDay(DateRange range, DashboardFilter filter) {
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>(
                rentalStatsDao.incomeByDay(range, filter, LocalDate.now(clock)));
        rentalStatsDao.depositDeductionsByDay(range, filter)
                .forEach((day, amount) -> byDay.merge(day, amount, BigDecimal::add));
        return byDay;
    }

    private static BigDecimal euros(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
