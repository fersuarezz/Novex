package giis.ips.repository.client;

import giis.ips.service.client.ClientDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcClientDao implements ClientDao {

    private static final String EXISTS_ACTIVE_CLIENT =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND u.active = true)";

    private final JdbcTemplate jdbc;

    @Override
    public boolean existsActive(long clientId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTS_ACTIVE_CLIENT, Boolean.class, clientId));
    }
}
