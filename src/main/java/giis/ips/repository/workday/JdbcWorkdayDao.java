package giis.ips.repository.workday;

import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.workday.WorkdayDao;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Repository
public class JdbcWorkdayDao implements WorkdayDao {

    private static final String SELECT_WORKDAYS =
            "SELECT id, type, contractStartDate, contractEndDate, startHour, activeDays, user_id FROM workday";

    private static final RowMapper<WorkdayEntity> ENTITY_MAPPER = (rs, rowNum) -> new WorkdayEntity(
            rs.getLong("id"),
            rs.getString("type"),
            rs.getObject("contractStartDate", LocalDate.class),
            rs.getObject("contractEndDate", LocalDate.class),
            rs.getTime("startHour").toLocalTime(),
            rs.getInt("activeDays"),
            rs.getLong("user_id")
    );

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcWorkdayDao(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<WorkdayDto> getActiveOn(Collection<Long> userIds, LocalDate date) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("userIds", userIds)
                .addValue("date", date);
        return jdbc.query(SELECT_WORKDAYS
                        + " WHERE user_id IN (:userIds)"
                        + " AND contractStartDate <= :date"
                        + " AND (contractEndDate IS NULL OR contractEndDate >= :date)"
                        + " ORDER BY user_id, startHour", params, ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private WorkdayDto toDto(WorkdayEntity entity) {
        return new WorkdayDto(
                entity.id(),
                entity.userId(),
                WorkdayType.valueOf(entity.type()),
                entity.contractStartDate(),
                entity.contractEndDate(),
                entity.startHour(),
                toDays(entity.activeDays())
        );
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
