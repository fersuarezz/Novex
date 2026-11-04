package giis.ips.repository.client;

import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class JdbcClientDao implements ClientDao {

    private static final String EXISTS_ACTIVE_CLIENT =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND u.active = true)";
    private static final String SELECT_IBANS = "SELECT id, iban FROM client WHERE id IN (:ids)";
    private static final String SELECT_CLIENTS =
            "SELECT u.id, u.name, u.surname, u.active FROM `user` u JOIN client c ON c.id = u.id"
                    + " ORDER BY u.name, u.surname, u.id";

    private static final RowMapper<UserDto> USER_MAPPER = (rs, rowNum) -> new UserDto(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getBoolean("active")
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public boolean existsActive(long clientId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTS_ACTIVE_CLIENT, Boolean.class, clientId));
    }

    @Override
    public List<UserDto> findAll() {
        return jdbc.query(SELECT_CLIENTS, USER_MAPPER);
    }

    @Override
    public Map<Long, String> getIbans(Collection<Long> clientIds) {
        if (clientIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> ibans = new HashMap<>();
        namedJdbc.query(SELECT_IBANS, Map.of("ids", clientIds), rs -> {
            ibans.put(rs.getLong("id"), rs.getString("iban"));
        });
        return ibans;
    }
}
