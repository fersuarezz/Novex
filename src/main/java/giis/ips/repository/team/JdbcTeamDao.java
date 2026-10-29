package giis.ips.repository.team;

import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.team.TeamDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class JdbcTeamDao implements TeamDao {

    private static final String SELECT_TEAMS = "SELECT id, name FROM team";
    private static final String SELECT_MEMBERS = "SELECT u.id, u.name, u.surname, u.active, e.team_id"
            + " FROM `user` u JOIN employee e ON e.id = u.id";
    private static final String SELECT_FACILITIES = "SELECT f.id, f.name, f.type, ft.type_usage, ft.allows_concurrent_courses, f.capacity, f.team_id"
            + " FROM facility f JOIN facility_type ft ON ft.name = f.type";

    private static final RowMapper<TeamEntity> ENTITY_MAPPER = (rs, rowNum) -> new TeamEntity(
            rs.getLong("id"),
            rs.getString("name")
    );

    private record Member(long teamId, UserDto user) {
    }

    private record AssignedFacility(long teamId, FacilityDto facility) {
    }

    private static final RowMapper<Member> MEMBER_MAPPER = (rs, rowNum) -> new Member(
            rs.getLong("team_id"),
            new UserDto(
                    rs.getLong("id"),
                    rs.getString("name"),
                    rs.getString("surname"),
                    Role.EMPLOYEE,
                    rs.getBoolean("active")
            )
    );

    private static final RowMapper<AssignedFacility> FACILITY_MAPPER = (rs, rowNum) -> new AssignedFacility(
            rs.getLong("team_id"),
            new FacilityDto(
                    rs.getLong("id"),
                    rs.getString("name"),
                    new FacilityTypeDto(rs.getString("type"), TypeUsage.valueOf(rs.getString("type_usage")),
                            rs.getBoolean("allows_concurrent_courses")),
                    rs.getInt("capacity"),
                    rs.getLong("team_id"))
    );

    private final JdbcTemplate jdbc;

    public JdbcTeamDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TeamDto> getAll() {
        Map<Long, List<UserDto>> members = jdbc.query(
                        SELECT_MEMBERS + " WHERE e.team_id IS NOT NULL ORDER BY u.surname, u.name", MEMBER_MAPPER)
                .stream()
                .collect(Collectors.groupingBy(Member::teamId,
                        Collectors.mapping(Member::user, Collectors.toList())));
        Map<Long, List<FacilityDto>> facilities = jdbc.query(
                        SELECT_FACILITIES + " WHERE f.team_id IS NOT NULL ORDER BY f.name", FACILITY_MAPPER)
                .stream()
                .collect(Collectors.groupingBy(AssignedFacility::teamId,
                        Collectors.mapping(AssignedFacility::facility, Collectors.toList())));

        return jdbc.query(SELECT_TEAMS + " ORDER BY name", ENTITY_MAPPER)
                .stream()
                .map(team -> new TeamDto(
                        team.id(),
                        team.name(),
                        members.getOrDefault(team.id(), List.of()),
                        facilities.getOrDefault(team.id(), List.of()))).toList();
    }


    @Override
    public boolean existsByName(String name) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM team WHERE name = ?", Integer.class, name);
        return count != null && count > 0;
    }

    @Override
    public long create(String name) {
        KeyHolder key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO team (name) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            return ps;
        }, key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }

    @Override
    public void assignMembers(long teamId, List<Long> userIds) {
        jdbc.batchUpdate("UPDATE employee SET team_id = ? WHERE id = ?",
                userIds.stream().map(id -> new Object[]{teamId, id}).toList());
    }

    @Override
    public void assignFacilities(long teamId, List<Long> facilityIds) {
        jdbc.batchUpdate("UPDATE facility SET team_id = ? WHERE id = ?",
                facilityIds.stream().map(id -> new Object[]{teamId, id}).toList());
    }

    @Override
    public Optional<TeamDto> findById(long id) {
        return jdbc.query(SELECT_TEAMS + " WHERE id = ?", ENTITY_MAPPER, id)
                .stream()
                .findFirst()
                .map(team -> new TeamDto(
                        team.id(),
                        team.name(),
                        findMembers(team.id()),
                        findFacilities(team.id())));
    }

    private List<UserDto> findMembers(long teamId) {
        return jdbc.query(SELECT_MEMBERS + " WHERE e.team_id = ? ORDER BY u.surname, u.name", MEMBER_MAPPER, teamId)
                .stream()
                .map(Member::user)
                .toList();
    }

    private List<FacilityDto> findFacilities(long teamId) {
        return jdbc.query(SELECT_FACILITIES + " WHERE f.team_id = ? ORDER BY f.name", FACILITY_MAPPER, teamId)
                .stream()
                .map(AssignedFacility::facility)
                .toList();
    }
    }
