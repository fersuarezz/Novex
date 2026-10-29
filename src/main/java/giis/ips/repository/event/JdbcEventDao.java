package giis.ips.repository.event;

import giis.ips.domain.model.event.EventDto;
import giis.ips.domain.model.event.EventType;
import giis.ips.service.event.EventDao;
import giis.ips.util.WeekDays;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Repository
public class JdbcEventDao implements EventDao {

    private static final String SQL_FIND_COURSES_ON = """
        SELECT id, name, type, start_date, end_date, activeDays, hora_inicio, duration_min, facility_id
        FROM `event`
        WHERE type = 'COURSE' AND ? BETWEEN start_date AND end_date
          AND (activeDays & ?) <> 0
        ORDER BY TIME(hora_inicio), id
        """;

    private static final RowMapper<EventDto> EVENT_MAPPER = (rs, rowNum) -> {
        LocalTime start = rs.getObject("hora_inicio", LocalDateTime.class).toLocalTime();
        return new EventDto(
                rs.getLong("id"),
                rs.getString("name"),
                EventType.valueOf(rs.getString("type")),
                rs.getObject("start_date", LocalDate.class),
                rs.getObject("end_date", LocalDate.class),
                WeekDays.toDays(rs.getInt("activeDays")),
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
        return jdbc.query(SQL_FIND_COURSES_ON, EVENT_MAPPER, day, WeekDays.bitOf(day.getDayOfWeek()));
    }
}
