package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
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

/** Cursos: lo recaudado por sus recibos, las inscripciones nuevas y la ocupación de los que se imparten. */
@Component
@RequiredArgsConstructor
public class CourseKpi implements KpiProvider {

    private final CourseStatsDao courseStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.COURSES;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        List<CourseEnrolmentDto> courses = courseStatsDao.enrolmentsByCourse(range, filter);
        long waitlist = courses.stream().mapToLong(CourseEnrolmentDto::waitlist).sum();
        long occupied = courses.stream().mapToLong(CourseEnrolmentDto::active).sum();
        long places = courses.stream().mapToLong(CourseEnrolmentDto::capacity).sum();
        List<ChartPointDto> points = courses.stream()
                .map(course -> ChartPointDto.literal(course.name(), BigDecimal.valueOf(course.active()), Paths.COURSES))
                .toList();
        return new KpiDto(key(),
                List.of(KpiMetricDto.euros("dashboard.metric.revenue", courseStatsDao.collectedRevenue(range, filter)),
                        KpiMetricDto.percent("dashboard.metric.occupancy", occupied, places),
                        KpiMetricDto.count("dashboard.metric.newEnrolments", courseStatsDao.newEnrolments(range, filter)),
                        KpiMetricDto.count("dashboard.metric.waitlist", waitlist)),
                new ChartDto(ChartType.BAR, KpiUnit.COUNT, points),
                Paths.COURSES);
    }
}
