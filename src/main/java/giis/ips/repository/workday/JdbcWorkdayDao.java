package giis.ips.repository.workday;

import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.workday.WorkdayDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.time.DayOfWeek;
import java.util.Objects;
import java.util.Set;

@Repository
public class JdbcWorkdayDao implements WorkdayDao {

    private static final String INSERT_WORKDAY =
            "INSERT INTO workday (type, contractStartDate, contractEndDate, startHour, activeDays, user_id) " +
            "VALUES (?, ?, ?, ?, ?, ?)";

    private final JdbcTemplate jdbc;

    public JdbcWorkdayDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long create(WorkdayDto workday) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_WORKDAY, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, workday.type().name());
            ps.setObject(2, workday.contractStartDate());
            if (workday.contractEndDate() != null) {
                ps.setObject(3, workday.contractEndDate());
            } else {
                ps.setNull(3, Types.DATE);
            }
            ps.setObject(4, workday.startHour());
            ps.setInt(5, toMask(workday.activeDays()));
            ps.setLong(6, workday.userId());
            return ps;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }


    private static int toMask(Set<DayOfWeek> days) {
        int mask = 0;
        for (DayOfWeek day : days) {
            mask |= 1 << (7 - day.getValue());
        }
        return mask;
    }
}
