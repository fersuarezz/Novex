package giis.ips.repository.user;

import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class JdbcUserDao implements UserDao {

    private static final String USER_COLUMNS = "SELECT u.id, u.nif, u.name, u.surname, u.email, u.active, e.team_id, ";
    private static final String SELECT_USERS = USER_COLUMNS
            + "CASE WHEN a.id IS NOT NULL THEN 'ADMIN'"
            + " WHEN e.id IS NOT NULL THEN 'EMPLOYEE'"
            + " WHEN c.id IS NOT NULL THEN 'CLIENT' END AS role"
            + " FROM `user` u"
            + " LEFT JOIN employee e ON e.id = u.id"
            + " LEFT JOIN admin a ON a.id = u.id"
            + " LEFT JOIN client c ON c.id = u.id";
    private static final String SELECT_EMPLOYEES = USER_COLUMNS
            + "'EMPLOYEE' AS role FROM `user` u JOIN employee e ON e.id = u.id";
    private static final String EXISTS_USER =
            "SELECT EXISTS(SELECT 1 FROM `user` WHERE %s = ?)";
    private static final String IS_ACTIVE_ADMIN =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN admin a ON a.id = u.id WHERE u.id = ? AND u.active = true)";
    private static final String INSERT_USER =
            "INSERT INTO `user` (nif, name, surname, email, active) VALUES (?, ?, ?, ?, ?)";
    private static final String INSERT_EMPLOYEE = "INSERT INTO employee (id) VALUES (?)";
    private static final String INSERT_ADMIN = "INSERT INTO admin (id) VALUES (?)";
    private static final String DEACTIVATE_USER =
            "UPDATE `user` SET active = false WHERE id = ?";
    private static final String UPDATE_USER =
            "UPDATE `user` SET nif = ?, name = ?, surname = ?, email = ? WHERE id = ?";

    private static final String NIF_CONSTRAINT = "uq_user_nif";

    private static final String OPEN_ASSIGNED_TICKETS =
            "(SELECT COUNT(*) FROM ticket t WHERE t.assignee_id = u.id AND t.status <> 'CLOSED')";
    private static final String SELECT_ACTIVE_INSTRUCTORS = SELECT_EMPLOYEES
            + " WHERE u.active = true AND e.is_instructor = true";
    private static final String SELECT_WORKERS_FROM_FACILITY = SELECT_EMPLOYEES
            + " WHERE e.team_id IN (SELECT team_id FROM facility WHERE id = ?)"
            + " AND u.active = true"
            + " ORDER BY " + OPEN_ASSIGNED_TICKETS + ", u.id";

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
        return jdbc.query(SELECT_USERS + " WHERE u.active = true", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<UserDto> getById(long id) {
        return jdbc.query(SELECT_USERS + " WHERE u.id = ?", ENTITY_MAPPER, id)
                .stream()
                .map(this::toDto)
                .findFirst();
    }

    @Override
    public List<EmployeeDto> getAllActiveEmployees() {
        return jdbc.query(SELECT_EMPLOYEES + " WHERE u.active = true ORDER BY u.surname, u.name", ENTITY_MAPPER)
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
        String insertRole = switch (newUser.role()) {
            case EMPLOYEE -> INSERT_EMPLOYEE;
            case ADMIN -> INSERT_ADMIN;
            case CLIENT -> throw new UnsupportedOperationException("Creating clients is not supported yet");
        };
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbc.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(INSERT_USER, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, newUser.nif());
                ps.setString(2, newUser.name());
                ps.setString(3, newUser.surname());
                ps.setString(4, newUser.email());
                ps.setBoolean(5, newUser.active());
                return ps;
            }, keyHolder);
        } catch (DuplicateKeyException e) {
            throw translate(e);
        }
        long id = Objects.requireNonNull(keyHolder.getKey()).longValue();
        jdbc.update(insertRole, id);
        return id;
    }

    @Override
    public void deactivate(long userId) {
        jdbc.update(DEACTIVATE_USER, userId);
    }

    @Override
    public void update(long userId, UpdateUserDto user) {
        try {
            jdbc.update(UPDATE_USER, user.nif(), user.name(), user.surname(), user.email(), userId);
        } catch (DuplicateKeyException e) {
            throw translate(e);
        }
    }

    @Override
    public boolean isAdmin(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(IS_ACTIVE_ADMIN, Boolean.class, userId));
    }

    @Override
    public List<UserDto> getWorkingOnFacilityOrderedByOpenedTickets(long facilityId) {
        return jdbc.query(SELECT_WORKERS_FROM_FACILITY, ENTITY_MAPPER, facilityId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<UserDto> getActiveEmployeesWithoutTeam() {
        return jdbc.query(SELECT_EMPLOYEES + " WHERE u.active = true AND e.team_id IS NULL"
                        + " AND e.is_instructor = false ORDER BY u.surname, u.name", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<EmployeeDto> getActiveInstructors() {
        return jdbc.query(SELECT_ACTIVE_INSTRUCTORS + " ORDER BY u.surname, u.name", ENTITY_MAPPER)
                .stream()
                .map(this::toEmployeeDto)
                .toList();
    }

    @Override
    public Optional<EmployeeDto> getActiveInstructorById(long id) {
        return jdbc.query(SELECT_ACTIVE_INSTRUCTORS + " AND u.id = ?", ENTITY_MAPPER, id)
                .stream()
                .map(this::toEmployeeDto)
                .findFirst();
    }

    @Override
    public Optional<EmployeeDto> getActiveEmployeeById(long id) {
        return jdbc.query(SELECT_EMPLOYEES + " WHERE u.id = ? AND u.active = true", ENTITY_MAPPER, id)
                .stream()
                .map(this::toEmployeeDto)
                .findFirst();
    }

    @Override
    public List<Long> findActiveTeammateIds(long teamId, long excludedUserId) {
        return jdbc.queryForList("SELECT u.id FROM `user` u JOIN employee e ON e.id = u.id"
                + " WHERE e.team_id = ? AND u.active = true AND u.id <> ?", Long.class, teamId, excludedUserId);
    }

    private RuntimeException translate(DuplicateKeyException e) {
        String message = e.getMessage();
        if (message != null && message.contains(NIF_CONSTRAINT))
            return new DuplicateNifException(e);
        return new DuplicateEmailException(e);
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
