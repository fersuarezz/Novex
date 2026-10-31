package giis.ips.repository.client;

import giis.ips.domain.model.client.ClientDto;
import giis.ips.service.client.ClientDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcClientDao implements ClientDao {

    private static final String EXISTS_ACTIVE_CLIENT =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND u.active = true)";
    private static final String SELECT_CLIENT_BY_ID =
            "SELECT u.id, u.name, u.surname, u.active, c.birth_date, c.iban, c.family_id"
                    + " FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ?";
    // Solo cuentan los familiares que siguen activos en el club
    private static final String HAS_FAMILY =
            "SELECT EXISTS(SELECT 1 FROM client c"
                    + " JOIN client o ON o.family_id = c.family_id AND o.id <> c.id"
                    + " JOIN `user` u ON u.id = o.id AND u.active = TRUE"
                    + " WHERE c.id = ?)";

    private static final RowMapper<ClientDto> CLIENT_MAPPER = (rs, rowNum) -> new ClientDto(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getBoolean("active"),
            rs.getObject("birth_date", LocalDate.class),
            rs.getString("iban"),
            rs.getObject("family_id", Long.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public boolean existsActive(long clientId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTS_ACTIVE_CLIENT, Boolean.class, clientId));
    }

    @Override
    public Optional<ClientDto> getById(long clientId) {
        return jdbc.query(SELECT_CLIENT_BY_ID, CLIENT_MAPPER, clientId)
                .stream()
                .findFirst();
    }

    @Override
    public boolean hasFamily(long clientId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(HAS_FAMILY, Boolean.class, clientId));
    }
}
