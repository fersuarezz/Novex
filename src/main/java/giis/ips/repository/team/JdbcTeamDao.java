package giis.ips.repository.team;

import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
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
                    Role.valueOf(rs.getString("role")),
                    rs.getBoolean("active")
            )
    );

    private static final RowMapper<AssignedFacility> FACILITY_MAPPER = (rs, rowNum) -> new AssignedFacility(
            rs.getLong("team_id"),
            new FacilityDto(
                    rs.getLong("id"),
                    rs.getString("name"),
                    FacilityType.valueOf(rs.getString("type")),
                    rs.getLong("team_id"))
    );

    private final JdbcTemplate jdbc;

    public JdbcTeamDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<TeamDto> getAll() {
        Map<Long, List<UserDto>> members = jdbc.query(
                        "SELECT id, name, surname, role, active, team_id FROM `user`"
                                + " WHERE team_id IS NOT NULL ORDER BY surname, name", MEMBER_MAPPER)
                .stream()
                .collect(Collectors.groupingBy(Member::teamId,
                        Collectors.mapping(Member::user, Collectors.toList())));
        Map<Long, List<FacilityDto>> facilities = jdbc.query(
                        "SELECT id, name, type, team_id FROM facility"
                                + " WHERE team_id IS NOT NULL ORDER BY name", FACILITY_MAPPER)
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
        jdbc.batchUpdate("UPDATE `user` SET team_id = ? WHERE id = ?",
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
        return jdbc.query("SELECT id, name, surname, role, active, team_id FROM `user`"
                        + " WHERE team_id = ? ORDER BY surname, name", MEMBER_MAPPER, teamId)
                .stream()
                .map(Member::user)
                .toList();
    }

    private List<FacilityDto> findFacilities(long teamId) {
        return jdbc.query("SELECT id, name, type, team_id FROM facility"
                        + " WHERE team_id = ? ORDER BY name", FACILITY_MAPPER, teamId)
                .stream()
                .map(AssignedFacility::facility)
                .toList();
    }
    }
