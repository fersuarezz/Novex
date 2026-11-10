package giis.ips.repository.dashboard;

import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.service.dashboard.CourseStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

@Repository
@RequiredArgsConstructor
public class JdbcCourseStatsDao implements CourseStatsDao {

    private static final String COURSE = "e.type = 'COURSE'";

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public Map<LocalDate, BigDecimal> collectedRevenueByDay(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
        jdbc.query("SELECT i.value_date AS day, SUM(i.amount) AS revenue FROM invoice i"
                        + " JOIN receipt r ON r.id = i.receipt_id"
                        + " JOIN `event` e ON e.id = i.event_id JOIN facility f ON f.id = e.facility_id"
                        + " WHERE " + COURSE + " AND r.status = '" + ReceiptStatus.COLLECTED.name() + "'"
                        + " AND i.value_date BETWEEN ? AND ?" + where.sql()
                        + " GROUP BY i.value_date",
                rs -> {
                    byDay.put(rs.getObject("day", LocalDate.class), rs.getBigDecimal("revenue"));
                }, where.argsAfter(range.from(), range.to()));
        return byDay;
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public long newEnrolments(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM event_subscription s"
                        + " JOIN `event` e ON e.id = s.event_id JOIN facility f ON f.id = e.facility_id"
                        + " WHERE " + COURSE + " AND s.status <> '" + SubscriptionStatus.CANCELLED.name() + "'"
                        + " AND s.created_at >= ? AND s.created_at < ?" + where.sql(),
                Long.class, where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
        return Objects.requireNonNull(count);
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public List<CourseEnrolmentDto> enrolmentsByCourse(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        return jdbc.query("SELECT e.id, e.name, e.capacity,"
                        + " SUM(CASE WHEN s.status = '" + SubscriptionStatus.ACTIVE.name() + "' THEN 1 ELSE 0 END) AS active,"
                        + " SUM(CASE WHEN s.status = '" + SubscriptionStatus.WAITLIST.name() + "' THEN 1 ELSE 0 END) AS waitlist"
                        + " FROM `event` e JOIN facility f ON f.id = e.facility_id"
                        + " LEFT JOIN event_subscription s ON s.event_id = e.id"
                        + " WHERE " + COURSE + " AND e.start_date <= ? AND e.end_date >= ?" + where.sql()
                        + " GROUP BY e.id, e.name, e.capacity, e.start_date ORDER BY e.start_date, e.name",
                (rs, rowNum) -> new CourseEnrolmentDto(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getInt("capacity"),
                        rs.getLong("active"),
                        rs.getLong("waitlist")),
                where.argsAfter(range.to(), range.from()));
    }
}
