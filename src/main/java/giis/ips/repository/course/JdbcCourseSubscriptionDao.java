package giis.ips.repository.course;

import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.EnrollmentCount;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.service.course.CourseSubscriptionDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcCourseSubscriptionDao implements CourseSubscriptionDao {

    private static final String SELECT_SUBSCRIPTIONS =
            "SELECT id, status, created_at, cancelled_at, event_id, client_id FROM event_subscription";
    private static final String CURRENT = " status <> '" + SubscriptionStatus.CANCELLED + "'";

    private static final String INSERT_SUBSCRIPTION =
            "INSERT INTO event_subscription (status, event_id, client_id) VALUES (?, ?, ?)";
    private static final String COUNT_BY_COURSE =
            "SELECT event_id, SUM(status = '" + SubscriptionStatus.ACTIVE + "') AS enrolled,"
                    + " SUM(status = '" + SubscriptionStatus.WAITLIST + "') AS waiting"
                    + " FROM event_subscription WHERE event_id IN (:courseIds) AND" + CURRENT + " GROUP BY event_id";
    private static final String WAITLIST_POSITIONS =
            "SELECT s.event_id, (SELECT COUNT(*) + 1 FROM event_subscription o WHERE o.event_id = s.event_id"
                    + " AND o.status = s.status AND (o.created_at < s.created_at"
                    + " OR (o.created_at = s.created_at AND o.id < s.id))) AS position"
                    + " FROM event_subscription s WHERE s.client_id = ? AND s.status = ?";
    private static final String CANCEL_SUBSCRIPTION =
            "UPDATE event_subscription SET status = ?, cancelled_at = CURRENT_TIMESTAMP WHERE id = ? AND" + CURRENT;
    private static final String ACTIVATE_SUBSCRIPTION =
            "UPDATE event_subscription SET status = ? WHERE id = ? AND status = ?";

    private static final RowMapper<CourseSubscriptionDto> MAPPER = (rs, rowNum) -> new CourseSubscriptionDto(
            rs.getLong("id"),
            rs.getLong("event_id"),
            rs.getLong("client_id"),
            SubscriptionStatus.valueOf(rs.getString("status")),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("cancelled_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public long insert(long courseId, long clientId, SubscriptionStatus status) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_SUBSCRIPTION, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, status.name());
            ps.setLong(2, courseId);
            ps.setLong(3, clientId);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public Optional<CourseSubscriptionDto> findCurrent(long courseId, long clientId) {
        return jdbc.query(SELECT_SUBSCRIPTIONS + " WHERE event_id = ? AND client_id = ? AND" + CURRENT,
                MAPPER, courseId, clientId).stream().findFirst();
    }

    @Override
    public List<CourseSubscriptionDto> findCurrentByClient(long clientId) {
        return jdbc.query(SELECT_SUBSCRIPTIONS + " WHERE client_id = ? AND" + CURRENT + " ORDER BY created_at, id",
                MAPPER, clientId);
    }

    @Override
    public Optional<CourseSubscriptionDto> findFirstWaiting(long courseId) {
        return jdbc.query(SELECT_SUBSCRIPTIONS + " WHERE event_id = ? AND status = ?"
                        + " ORDER BY created_at, id LIMIT 1",
                MAPPER, courseId, SubscriptionStatus.WAITLIST.name()).stream().findFirst();
    }

    @Override
    public Map<Long, EnrollmentCount> countByCourses(Collection<Long> courseIds) {
        if (courseIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, EnrollmentCount> counts = new HashMap<>();
        namedJdbc.query(COUNT_BY_COURSE, Map.of("courseIds", courseIds), rs -> {
            counts.put(rs.getLong("event_id"), new EnrollmentCount(rs.getInt("enrolled"), rs.getInt("waiting")));
        });
        return counts;
    }

    @Override
    public Map<Long, Integer> waitlistPositions(long clientId) {
        Map<Long, Integer> positions = new HashMap<>();
        jdbc.query(WAITLIST_POSITIONS, rs -> {
            positions.put(rs.getLong("event_id"), rs.getInt("position"));
        }, clientId, SubscriptionStatus.WAITLIST.name());
        return positions;
    }

    @Override
    public boolean cancel(long subscriptionId) {
        return jdbc.update(CANCEL_SUBSCRIPTION, SubscriptionStatus.CANCELLED.name(), subscriptionId) == 1;
    }

    @Override
    public boolean activate(long subscriptionId) {
        return jdbc.update(ACTIVATE_SUBSCRIPTION, SubscriptionStatus.ACTIVE.name(), subscriptionId,
                SubscriptionStatus.WAITLIST.name()) == 1;
    }
}
