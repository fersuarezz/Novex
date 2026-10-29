package giis.ips.repository.event;

import giis.ips.domain.model.event.EventDto;
import giis.ips.domain.model.event.EventType;
import giis.ips.service.event.EventDao;
import giis.ips.repository.ActiveDays;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

@Repository
public class JdbcEventDao implements EventDao {

    private static final String SQL_FIND_COURSES_ON = """
        SELECT id, name, type, start_date, end_date, active_days, start_time, duration_min, facility_id
        FROM `event`
        WHERE type = 'COURSE' AND ? BETWEEN start_date AND end_date
          AND (active_days & ?) <> 0
        ORDER BY start_time, id
        """;

    private static final RowMapper<EventDto> EVENT_MAPPER = (rs, rowNum) -> {
        LocalTime start = rs.getTime("start_time").toLocalTime();
        return new EventDto(
                rs.getLong("id"),
                rs.getString("name"),
                EventType.valueOf(rs.getString("type")),
                rs.getObject("start_date", LocalDate.class),
                rs.getObject("end_date", LocalDate.class),
                ActiveDays.toDays(rs.getInt("active_days")),
                start,
                start.plusMinutes(rs.getInt("duration_min")),
                rs.getLong("facility_id")
        );
    };

    private final JdbcTemplate jdbc;

    public JdbcEventDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<EventDto> getCoursesOn(LocalDate day) {
        return jdbc.query(SQL_FIND_COURSES_ON, EVENT_MAPPER, day, ActiveDays.toMask(EnumSet.of(day.getDayOfWeek())));
    }
}
