package giis.ips.repository.workday;

import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.workday.WorkdayDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;

@Repository
public class JdbcWorkdayDao implements WorkdayDao {

    private static final String INSERT_WORKDAY =
            "INSERT INTO workday (type, contractStartDate, contractEndDate, startHour, activeDays, user_id) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SELECT_WORKDAYS =
            "SELECT id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id FROM workday";

    private static final String UPDATE_WORKDAY =
            "UPDATE workday SET type = ?, contractStartDate = ?, contractEndDate = ?, startHour = ?, activeDays = ? WHERE id = ?";

    private static final String DELETE_WORKDAY = "DELETE FROM workday WHERE id = ?";

    private static final String SELECT_WORKDAYS_BETWEEN =
            SELECT_WORKDAYS
                    + " WHERE user_id IN (:userIds)"
                    + " AND contractStartDate <= :end"
                    + " AND contractEndDate >= :start"
                    + " ORDER BY user_id, contractStartDate";

    private static final RowMapper<WorkdayEntity> ENTITY_MAPPER = (rs, rowNum) -> new WorkdayEntity(
            rs.getLong("id"),
            rs.getString("type"),
            rs.getObject("contractStartDate", LocalDate.class),
            rs.getObject("contractEndDate", LocalDate.class),
            rs.getTime("startHour").toLocalTime(),
            rs.getInt("activeDays"),
            rs.getLong("user_id")
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public JdbcWorkdayDao(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.namedJdbc = namedJdbc;
        this.jdbc = jdbc;
    }

    @Override
    public long create(WorkdayDto workday) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_WORKDAY, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, workday.type().name());
            ps.setObject(2, workday.contractStartDate());
            ps.setObject(3, workday.contractEndDate());
            ps.setObject(4, workday.startHour());
            ps.setInt(5, toMask(workday.activeDays()));
            ps.setLong(6, workday.userId());
            return ps;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    @Override
    public void update(WorkdayDto workday) {
        jdbc.update(UPDATE_WORKDAY,
                workday.type().name(),
                workday.contractStartDate(),
                workday.contractEndDate(),
                workday.startHour(),
                toMask(workday.activeDays()),
                workday.id()
        );
    }

    @Override
    public boolean delete(long id) {
        return jdbc.update(DELETE_WORKDAY, id) == 1;
    }

    @Override
    public List<WorkdayDto> getActiveOn(Collection<Long> userIds, LocalDate date) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("userIds", userIds)
                .addValue("date", date);
        return namedJdbc.query(SELECT_WORKDAYS
                        + " WHERE user_id IN (:userIds)"
                        + " AND contractStartDate <= :date"
                        + " AND contractEndDate >= :date"
                        + " ORDER BY user_id, startHour", params, ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<WorkdayDto> getActiveOn(long userId, LocalDate date) {
        return getActiveOn(List.of(userId), date);
    }

    @Override
    public List<WorkdayDto> getActiveOn(LocalDate date) {
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("date", date);
        return namedJdbc.query(SELECT_WORKDAYS
                        + " WHERE contractStartDate <= :date"
                        + " AND contractEndDate >= :date"
                        , params,ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<WorkdayDto> getAllByUsers(Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("userIds", userIds);
        return namedJdbc.query(SELECT_WORKDAYS
                        + " WHERE user_id IN (:userIds)"
                        + " ORDER BY user_id, contractStartDate", params, ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<WorkdayDto> getOverlapping(long userId, LocalDate from, LocalDate to) {
        return getOverlapping(List.of(userId), from, to);
    }

    @Override
    public List<WorkdayDto> getOverlapping(Collection<Long> userIds, LocalDate from, LocalDate to) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("userIds", userIds)
                .addValue("from", from)
                .addValue("to", to);
        return namedJdbc.query(SELECT_WORKDAYS
                        + " WHERE user_id IN (:userIds)"
                        + " AND contractStartDate <= :to"
                        + " AND contractEndDate >= :from"
                        + " ORDER BY user_id, contractStartDate", params, ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<WorkdayDto> getActiveBetween(Collection<Long> userIds, LocalDate start, LocalDate end) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("userIds", userIds)
                .addValue("start", start)
                .addValue("end", end);
        return namedJdbc.query(SELECT_WORKDAYS_BETWEEN, params, ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private WorkdayDto toDto(WorkdayEntity entity) {
        return new WorkdayDto(
                entity.id(),
                WorkdayType.valueOf(entity.type()),
                entity.contractStartDate(),
                entity.contractEndDate(),
                entity.startHour(),
                toDays(entity.activeDays()),
                entity.userId()
        );
    }

    private static int toMask(Set<DayOfWeek> days) {
        int mask = 0;
        for (DayOfWeek day : days) {
            mask |= 1 << (7 - day.getValue());
        }
        return mask;
    }

    /**
     * Convierte el mapa de bits de dias activos: lunes = 64, martes = 32 ... sabado = 2, domingo = 1.
     */
    static Set<DayOfWeek> toDays(int activeDays) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            int bit = 1 << (DayOfWeek.SUNDAY.getValue() - day.getValue());
            if ((activeDays & bit) != 0) {
                days.add(day);
            }
        }
        return days;
    }
}

