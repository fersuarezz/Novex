package giis.ips.repository.course;

import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.repository.ActiveDays;
import giis.ips.service.course.CourseDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcCourseDao implements CourseDao {

    private static final String COURSE_TYPE = "COURSE";

    private static final String SELECT_EVENTS =
            "SELECT ev.id, ev.name, ev.start_date, ev.end_date, ev.start_time, ev.duration_min, ev.active_days,"
                    + " ev.capacity, ev.facility_id, ev.instructor_id"
                    + " FROM `event` ev";
    private static final String SELECT_COURSES = SELECT_EVENTS + " WHERE ev.type = '" + COURSE_TYPE + "'";
    private static final String OVERLAPPING_DATES = " AND ev.start_date <= ? AND ev.end_date >= ?";

    private static final String LOCK_EVENT = "SELECT id FROM `event` WHERE id = ? FOR UPDATE";
    private static final String INSERT_COURSE =
            "INSERT INTO `event` (name, type, start_date, end_date, start_time, duration_min, active_days,"
                    + " capacity, facility_id, instructor_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final RowMapper<CourseEntity> ENTITY_MAPPER = (rs, rowNum) -> new CourseEntity(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getObject("start_date", LocalDate.class),
            rs.getObject("end_date", LocalDate.class),
            rs.getTime("start_time").toLocalTime(),
            rs.getInt("duration_min"),
            rs.getInt("active_days"),
            rs.getInt("capacity"),
            rs.getLong("facility_id"),
            rs.getObject("instructor_id", Long.class)
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public long insert(NewCourseDto course) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_COURSE, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, course.name());
            ps.setString(2, COURSE_TYPE);
            ps.setObject(3, course.startDate());
            ps.setObject(4, course.endDate());
            ps.setObject(5, course.startTime());
            ps.setInt(6, course.durationMin());
            ps.setInt(7, ActiveDays.toMask(course.days()));
            ps.setInt(8, course.capacity());
            ps.setLong(9, course.facilityId());
            ps.setLong(10, course.instructorId());
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public List<Course> findAll() {
        return query(SELECT_COURSES + " ORDER BY ev.start_date, ev.id");
    }

    @Override
    public List<Course> findByFacility(long facilityId) {
        return query(SELECT_COURSES + " AND ev.facility_id = ? ORDER BY ev.start_date, ev.id", facilityId);
    }

    @Override
    public Optional<Course> findById(long id) {
        return query(SELECT_COURSES + " AND ev.id = ?", id).stream().findFirst();
    }

    @Override
    public List<Course> findOn(LocalDate day) {
        return query(SELECT_COURSES + OVERLAPPING_DATES + " AND (ev.active_days & ?) <> 0 ORDER BY ev.start_time, ev.id",
                day, day, ActiveDays.toMask(EnumSet.of(day.getDayOfWeek())));
    }

    @Override
    public List<Course> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return namedJdbc.query(SELECT_COURSES + " AND ev.id IN (:ids) ORDER BY ev.start_date, ev.id",
                        Map.of("ids", ids), ENTITY_MAPPER)
                .stream().map(this::toCourse).toList();
    }

    @Override
    public Optional<Course> findByIdForUpdate(long id) {
        if (jdbc.queryForList(LOCK_EVENT, Long.class, id).isEmpty()) {
            return Optional.empty();
        }
        return findById(id);
    }

    @Override
    public List<Course> findByFacilityBetween(long facilityId, LocalDate from, LocalDate to) {
        return query(SELECT_EVENTS + " WHERE ev.facility_id = ?" + OVERLAPPING_DATES, facilityId, to, from);
    }

    @Override
    public List<Course> findByInstructorBetween(long instructorId, LocalDate from, LocalDate to) {
        return query(SELECT_EVENTS + " WHERE ev.instructor_id = ?" + OVERLAPPING_DATES, instructorId, to, from);
    }

    private List<Course> query(String sql, Object... args) {
        return jdbc.query(sql, ENTITY_MAPPER, args).stream().map(this::toCourse).toList();
    }

    private Course toCourse(CourseEntity entity) {
        return new Course(
                entity.id(),
                entity.name(),
                new CourseSchedule(entity.startDate(), entity.endDate(), entity.startTime(),
                        entity.durationMin(), ActiveDays.toDays(entity.activeDays())),
                entity.capacity(),
                entity.facilityId(),
                entity.instructorId()
        );
    }
}
