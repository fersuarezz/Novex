package giis.ips.repository.user;

import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.user.UserDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class JdbcUserDao implements UserDao {

    private static final String SELECT_USERS =
            "SELECT id, nif, name, surname, email, role, active, team_id FROM `user`";
    private static final String EXISTS_USER =
            "SELECT EXISTS(SELECT 1 FROM `user` WHERE %s = ?)";
    private static final String INSERT_USER =
            "INSERT INTO `user` (nif, name, surname, email, role, active) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String DELETE_USER =
            "DELETE FROM `user` WHERE id = ?";


    private static final String NOT_ABSENT = """
            NOT EXISTS (
                SELECT 1 FROM absence_request a
                WHERE a.requester_id = w.user_id
                  AND a.status = 'APPROVED'
                  AND a.startDate <= d.day
                  AND DATE_ADD(a.startDate, INTERVAL a.days DAY) > d.day
            )""";
    private static final String WORKS_IN_NEXT_24H = """
            EXISTS (
                SELECT 1 FROM workday w
                CROSS JOIN (SELECT DATE(?) AS day UNION ALL SELECT DATE(?) + INTERVAL 1 DAY) d
                WHERE w.user_id = `user`.id
                  AND d.day BETWEEN w.contractStartDate AND COALESCE(w.contractEndDate, '9999-12-31')
                  AND w.activeDays & (1 << (6 - WEEKDAY(d.day))) <> 0
                  AND TIMESTAMP(d.day, w.startHour) < ? + INTERVAL 24 HOUR
                  AND TIMESTAMP(d.day, w.startHour) + INTERVAL IF(w.type = 'FULL_TIME', ?, ?) HOUR > ?""" +
            " AND " + NOT_ABSENT + ")";
    private static final String OPEN_ASSIGNED_TICKETS =
            "(SELECT COUNT(*) FROM ticket t WHERE t.assignee_id = `user`.id AND t.status <> 'CLOSED')";
    private static final String SELECT_WORKER_WITH_LESS_ASSIGNMENTS = SELECT_USERS
            + " WHERE team_id IN (SELECT team_id FROM facility WHERE id = ?)"
            + " AND role = 'EMPLOYEE' AND active = true"
            + " AND " + WORKS_IN_NEXT_24H
            + " ORDER BY " + OPEN_ASSIGNED_TICKETS + ", id LIMIT 1";

    private static final RowMapper<UserEntity> ENTITY_MAPPER = (rs, rowNum) -> new UserEntity(
            rs.getLong("id"),
            rs.getString("nif"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getString("email"),
            rs.getString("role"),
            rs.getBoolean("active"),
            rs.getObject("team_id", Long.class)
    );

    private final JdbcTemplate jdbc;

    public JdbcUserDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<UserDto> getAllActive() {
        return jdbc.query(SELECT_USERS + " WHERE active = true", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<UserDto> getById(long id) {
        return jdbc.query(SELECT_USERS + " WHERE id = ?", ENTITY_MAPPER, id)
                .stream()
                .map(this::toDto)
                .findFirst();
    }

    @Override
    public List<EmployeeDto> getAllActiveEmployees() {
        return jdbc.query(SELECT_USERS + " WHERE active = true AND role = ? ORDER BY surname, name",
                        ENTITY_MAPPER, Role.EMPLOYEE.name())
                .stream()
                .map(this::toEmployeeDto)
                .toList();
    }

    @Override
    public boolean existsByNif(String nif) {
        return Boolean.TRUE.equals(jdbc.queryForObject(String.format(EXISTS_USER, "nif"), Boolean.class, nif));
    }

    @Override
    public boolean existsByEmail(String email) {
        return Boolean.TRUE.equals(jdbc.queryForObject(String.format(EXISTS_USER, "email"), Boolean.class, email));
    }

    @Override
    public long create(NewUserDto newUser) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_USER, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, newUser.nif());
            ps.setString(2, newUser.name());
            ps.setString(3, newUser.surname());
            ps.setString(4, newUser.email());
            ps.setString(5, newUser.role().name());
            ps.setBoolean(6, newUser.active());
            return ps;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    @Override
    public void delete(long userId) {
        jdbc.update(DELETE_USER, userId);
    }

    @Override
    public Optional<UserDto> getWorkerWorkingOnFacilityWithLessAssignments(long facilityId, LocalDateTime from) {
        return jdbc.query(SELECT_WORKER_WITH_LESS_ASSIGNMENTS, ENTITY_MAPPER,
                        facilityId, from, from, from,
                        WorkdayType.FULL_TIME.getDailyHours(), WorkdayType.PART_TIME.getDailyHours(), from)
                .stream()
                .map(this::toDto)
                .findFirst();
    }

    @Override
    public List<UserDto> getActiveEmployeesWithoutTeam() {
        return jdbc.query(SELECT_USERS + " WHERE active = true AND role = 'EMPLOYEE' AND team_id IS NULL"
                        + " ORDER BY surname, name", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<EmployeeDto> getActiveEmployeeById(long id) {
        return jdbc.query(SELECT_USERS + " WHERE id = ? AND role = 'EMPLOYEE' AND active = true", ENTITY_MAPPER, id)
                .stream()
                .map(this::toEmployeeDto)
                .findFirst();
    }

    private EmployeeDto toEmployeeDto(UserEntity entity) {
        return new EmployeeDto(
                entity.id(),
                entity.nif(),
                entity.name(),
                entity.surname(),
                entity.email(),
                null,
                entity.teamId()
        );
    }

    private UserDto toDto(UserEntity entity) {
        return new UserDto(
                entity.id(),
                entity.name(),
                entity.surname(),
                Role.valueOf(entity.role()),
                entity.active()
        );
    }
}
