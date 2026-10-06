package giis.ips.repository.user;

import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcUserDao implements UserDao {

    private static final String SELECT_USERS =
            "SELECT id, nif, name, surname, email, role, active, team_id FROM `user`";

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
    public List<UserDto> getActiveEmployeesWithoutTeam() {
        return jdbc.query(SELECT_USERS + " WHERE active = true AND role = 'EMPLOYEE' AND team_id IS NULL"
                        + " ORDER BY surname, name", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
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
