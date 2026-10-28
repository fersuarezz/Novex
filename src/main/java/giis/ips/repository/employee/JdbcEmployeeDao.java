package giis.ips.repository.employee;

import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.employee.EmployeeDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcEmployeeDao implements EmployeeDao {

    private static final String SELECT_EMPLOYEES =
            "SELECT u.id, u.nif, u.name, u.surname, u.email, u.active, e.team_id"
                    + " FROM `user` u JOIN employee e ON e.id = u.id";
    private static final String ACTIVE = " WHERE u.active = true";
    private static final String BY_NAME = " ORDER BY u.surname, u.name";

    private static final String SELECT_ACTIVE_INSTRUCTORS = SELECT_EMPLOYEES + ACTIVE + " AND e.is_instructor = true";
    private static final String OPEN_ASSIGNED_TICKETS =
            "(SELECT COUNT(*) FROM ticket t WHERE t.assignee_id = u.id AND t.status <> 'CLOSED')";
    private static final String SELECT_WORKERS_FROM_FACILITY = SELECT_EMPLOYEES
            + " WHERE e.team_id IN (SELECT team_id FROM facility WHERE id = ?)"
            + " AND u.active = true"
            + " ORDER BY " + OPEN_ASSIGNED_TICKETS + ", u.id";

    private static final String SELECT_TEAMMATE_IDS =
            "SELECT u.id FROM `user` u JOIN employee e ON e.id = u.id"
                    + " WHERE e.team_id = ? AND u.active = true AND u.id <> ?";
    private static final String INSERT_EMPLOYEE = "INSERT INTO employee (id, is_instructor) VALUES (?, ?)";

    private static final RowMapper<EmployeeEntity> ENTITY_MAPPER = (rs, rowNum) -> new EmployeeEntity(
            rs.getLong("id"),
            rs.getString("nif"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getString("email"),
            rs.getBoolean("active"),
            rs.getObject("team_id", Long.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public List<EmployeeDto> getAllActive() {
        return jdbc.query(SELECT_EMPLOYEES + ACTIVE + BY_NAME, ENTITY_MAPPER)
                .stream()
                .map(this::toEmployeeDto)
                .toList();
    }

    @Override
    public Optional<EmployeeDto> getActiveById(long id) {
        return jdbc.query(SELECT_EMPLOYEES + " WHERE u.id = ? AND u.active = true", ENTITY_MAPPER, id)
                .stream()
                .map(this::toEmployeeDto)
                .findFirst();
    }

    @Override
    public List<UserDto> getActiveWithoutTeam() {
        return jdbc.query(SELECT_EMPLOYEES + ACTIVE + " AND e.team_id IS NULL AND e.is_instructor = false" + BY_NAME,
                        ENTITY_MAPPER)
                .stream()
                .map(this::toUserDto)
                .toList();
    }

    @Override
    public List<EmployeeDto> getActiveInstructors() {
        return jdbc.query(SELECT_ACTIVE_INSTRUCTORS + BY_NAME, ENTITY_MAPPER)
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
    public List<Long> findActiveTeammateIds(long teamId, long excludedUserId) {
        return jdbc.queryForList(SELECT_TEAMMATE_IDS, Long.class, teamId, excludedUserId);
    }

    @Override
    public List<UserDto> getWorkingOnFacilityOrderedByOpenedTickets(long facilityId) {
        return jdbc.query(SELECT_WORKERS_FROM_FACILITY, ENTITY_MAPPER, facilityId)
                .stream()
                .map(this::toUserDto)
                .toList();
    }

    @Override
    public void insert(long userId, boolean instructor) {
        jdbc.update(INSERT_EMPLOYEE, userId, instructor);
    }

    private EmployeeDto toEmployeeDto(EmployeeEntity entity) {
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

    private UserDto toUserDto(EmployeeEntity entity) {
        return new UserDto(entity.id(), entity.name(), entity.surname(), Role.EMPLOYEE, entity.active());
    }
}
