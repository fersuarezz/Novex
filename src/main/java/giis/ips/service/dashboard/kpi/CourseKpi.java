package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.KpiProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Cursos que se imparten en el periodo: su ocupación, las inscripciones nuevas y la lista de espera. La gráfica da la
 * ocupación de cada curso sobre su aforo, que dice más que el número de inscritos. Lo recaudado sale en
 * {@link RevenueKpi}.
 */
@Component
@RequiredArgsConstructor
public class CourseKpi implements KpiProvider {

    private final CourseStatsDao courseStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.COURSES;
    }

    @Override
    public DashboardActivity activity() {
        return DashboardActivity.COURSES;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        List<CourseEnrolmentDto> courses = courseStatsDao.enrolmentsByCourse(range, filter);
        long waitlist = courses.stream().mapToLong(CourseEnrolmentDto::waitlist).sum();
        long occupied = courses.stream().mapToLong(CourseEnrolmentDto::active).sum();
        long places = courses.stream().mapToLong(CourseEnrolmentDto::capacity).sum();
        List<ChartPointDto> points = Ranking.byValue(courses.stream()
                .map(course -> ChartPointDto.literal(course.name(),
                        Objects.requireNonNullElse(KpiMetricDto.percentOf(course.active(), course.capacity()), BigDecimal.ZERO),
                        Paths.COURSES).withWaitlist(course.waitlist()))
                .toList());
        return new KpiDto(key(),
                List.of(KpiMetricDto.percent("dashboard.metric.occupancy", occupied, places),
                        KpiMetricDto.count("dashboard.metric.newEnrolments", courseStatsDao.newEnrolments(range, filter)),
                        KpiMetricDto.count("dashboard.metric.waitlist", waitlist)),
                new ChartDto(ChartType.BAR, KpiUnit.PERCENT, points),
                Paths.COURSES);
    }
}
