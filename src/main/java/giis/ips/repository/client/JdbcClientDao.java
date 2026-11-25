package giis.ips.repository.client;

import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.client.ClientCredentials;
import giis.ips.domain.model.client.ClientDto;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.MemberRegistration;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class JdbcClientDao implements ClientDao {

    private static final String EXISTS_ACTIVE_CLIENT =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND u.active = true AND c.deleted_at IS NULL)";
    private static final String SELECT_CLIENT_BY_ID =
            "SELECT u.id, u.name, u.surname, u.active, c.birth_date, c.iban, c.family_id"
                    + " FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND c.deleted_at IS NULL";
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
    private static final String IS_MEMBER = "SELECT EXISTS(SELECT 1 FROM client WHERE id = ? AND deleted_at IS NULL)";
    private static final String HAS_ROW = "SELECT EXISTS(SELECT 1 FROM client WHERE id = ?)";
    private static final String SELECT_PROFILE =
            "SELECT u.id, u.nif, u.name, u.surname, u.email, c.birth_date, c.iban, c.accepts_communications"
                    + " FROM `user` u JOIN client c ON c.id = u.id WHERE u.id = ? AND c.deleted_at IS NULL";
    private static final String SELECT_CREDENTIALS_BY_EMAIL =
            "SELECT c.id, c.password_hash FROM `user` u JOIN client c ON c.id = u.id"
                    + " WHERE u.email = ? AND u.active = TRUE AND c.deleted_at IS NULL AND c.password_hash IS NOT NULL";
    private static final String INSERT_CLIENT =
            "INSERT INTO client (id, birth_date, iban, password_hash, terms_accepted_at, accepts_communications)"
                    + " VALUES (?, ?, ?, ?, ?, ?)";
    private static final String REACTIVATE_CLIENT =
            "UPDATE client SET birth_date = ?, iban = ?, password_hash = ?, terms_accepted_at = ?,"
                    + " accepts_communications = ?, deleted_at = NULL"
                    + " WHERE id = ?";
    private static final String UPDATE_DETAILS = "UPDATE client SET birth_date = ?, iban = ?, accepts_communications = ? WHERE id = ?";
    private static final String MARK_DELETED =
            "UPDATE client SET birth_date = NULL, iban = NULL, password_hash = NULL, terms_accepted_at = NULL,"
                    + " accepts_communications = FALSE,"
                    + " family_id = NULL, booking_blocked_until = NULL, deleted_at = CURRENT_TIMESTAMP WHERE id = ?";
    private static final String SELECT_IBANS = "SELECT id, iban FROM client WHERE id IN (:ids) AND iban IS NOT NULL";
    private static final String SELECT_CLIENTS =
            "SELECT u.id, u.name, u.surname, u.active FROM `user` u JOIN client c ON c.id = u.id"
                    + " ORDER BY u.name, u.surname, u.id";

    private static final RowMapper<UserDto> USER_MAPPER = (rs, rowNum) -> new UserDto(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getBoolean("active")
    );

    private static final RowMapper<ClientProfileDto> PROFILE_MAPPER = (rs, rowNum) -> new ClientProfileDto(
            rs.getLong("id"),
            rs.getString("nif"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getString("email"),
            rs.getObject("birth_date", LocalDate.class),
            rs.getString("iban"),
            rs.getBoolean("accepts_communications")
    );

    private static final String SELECT_ACTIVE_CLIENTS =
            "SELECT u.id, u.nif, CONCAT(u.name, ' ', u.surname) AS full_name"
                    + " FROM `user` u JOIN client c ON c.id = u.id WHERE u.active = true AND c.deleted_at IS NULL";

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

    @Override
    public boolean isMember(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(IS_MEMBER, Boolean.class, userId));
    }

    @Override
    public boolean hasRow(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(HAS_ROW, Boolean.class, userId));
    }

    @Override
    public Optional<ClientProfileDto> findProfile(long clientId) {
        return jdbc.query(SELECT_PROFILE, PROFILE_MAPPER, clientId).stream().findFirst();
    }

    @Override
    public Optional<ClientCredentials> findCredentialsByEmail(String email) {
        return jdbc.query(SELECT_CREDENTIALS_BY_EMAIL,
                        (rs, rowNum) -> new ClientCredentials(rs.getLong("id"), rs.getString("password_hash")), email)
                .stream()
                .findFirst();
    }

    @Override
    public void insert(long userId, MemberRegistration registration) {
        jdbc.update(INSERT_CLIENT, userId, registration.birthDate(), registration.iban(),
                registration.passwordHash(), Timestamp.from(registration.termsAcceptedAt()),
                registration.acceptsCommunications());
    }

    @Override
    public void reactivate(long userId, MemberRegistration registration) {
        jdbc.update(REACTIVATE_CLIENT, registration.birthDate(), registration.iban(), registration.passwordHash(),
                Timestamp.from(registration.termsAcceptedAt()), registration.acceptsCommunications(), userId);
    }

    @Override
    public void updateDetails(long clientId, LocalDate birthDate, String iban, boolean acceptsCommunications) {
        jdbc.update(UPDATE_DETAILS, birthDate, iban, acceptsCommunications, clientId);
    }

    @Override
    public void markDeleted(long clientId) {
        jdbc.update(MARK_DELETED, clientId);
    }
}
