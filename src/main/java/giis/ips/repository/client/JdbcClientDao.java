package giis.ips.repository.client;

import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.service.client.ClientDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class JdbcClientDao implements ClientDao {

    private static final String EXISTS_ACTIVE_CLIENT =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND u.active = true)";

    private static final String SELECT_ACTIVE_CLIENTS =
            "SELECT u.id, u.nif, CONCAT(u.name, ' ', u.surname) AS full_name"
                    + " FROM `user` u JOIN client c ON c.id = u.id WHERE u.active = true";

    private static final RowMapper<PartnerDto> PARTNER_MAPPER = (rs, rowNum) -> new PartnerDto(
            rs.getLong("id"),
            rs.getString("nif"),
            rs.getString("full_name")
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public boolean existsActive(long clientId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTS_ACTIVE_CLIENT, Boolean.class, clientId));
    }

    @Override
    public List<PartnerDto> findActiveByNifs(Collection<String> nifs) {
        if (nifs.isEmpty())
            return List.of();
        return namedJdbc.query(SELECT_ACTIVE_CLIENTS + " AND u.nif IN (:nifs)", Map.of("nifs", nifs), PARTNER_MAPPER);
    }
}
