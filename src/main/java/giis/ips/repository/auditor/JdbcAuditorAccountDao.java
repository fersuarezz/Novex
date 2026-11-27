package giis.ips.repository.auditor;

import giis.ips.domain.model.auditor.AuditorAccountDto;
import giis.ips.domain.model.auditor.AuditorCredentials;
import giis.ips.service.auditor.AuditorAccountDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcAuditorAccountDao implements AuditorAccountDao {

    private static final String SELECT_ACCOUNTS =
            "SELECT u.id, u.nif, u.name, u.surname, u.email, a.expires_on,"
                    + " a.password_hash IS NOT NULL AS has_password"
                    + " FROM auditor a JOIN `user` u ON u.id = a.id"
                    + " WHERE a.deleted_at IS NULL";
    private static final String SELECT_CREDENTIALS =
            "SELECT a.id, a.password_hash, a.expires_on FROM auditor a JOIN `user` u ON u.id = a.id"
                    + " WHERE u.email = ? AND u.active = true AND a.deleted_at IS NULL"
                    + " AND a.password_hash IS NOT NULL";
    private static final String INSERT_AUDITOR =
            "INSERT INTO auditor (id, password_hash, expires_on) VALUES (?, ?, ?)";
    private static final String IS_DELETED =
            "SELECT EXISTS(SELECT 1 FROM auditor WHERE id = ? AND deleted_at IS NOT NULL)";
    private static final String RESTORE_AUDITOR =
            "UPDATE auditor SET deleted_at = NULL, password_hash = ?, expires_on = ? WHERE id = ?";
    private static final String UPDATE_EXPIRY =
            "UPDATE auditor SET expires_on = ? WHERE id = ?";
    private static final String UPDATE_PASSWORD =
            "UPDATE auditor SET password_hash = ? WHERE id = ?";
    private static final String DELETE_AUDITOR =
            "UPDATE auditor SET deleted_at = CURRENT_TIMESTAMP, password_hash = NULL WHERE id = ?";

    private static final RowMapper<AuditorAccountDto> ACCOUNT_MAPPER = (rs, rowNum) -> new AuditorAccountDto(
            rs.getLong("id"),
            rs.getString("nif"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getString("email"),
            rs.getDate("expires_on").toLocalDate(),
            rs.getBoolean("has_password"));

    private final JdbcTemplate jdbc;

    public JdbcAuditorAccountDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<AuditorAccountDto> getAll() {
        return jdbc.query(SELECT_ACCOUNTS + " ORDER BY a.expires_on DESC, u.surname, u.name", ACCOUNT_MAPPER);
    }

    @Override
    public Optional<AuditorAccountDto> findById(long userId) {
        return jdbc.query(SELECT_ACCOUNTS + " AND a.id = ?", ACCOUNT_MAPPER, userId).stream().findFirst();
    }

    @Override
    public Optional<AuditorCredentials> findCredentialsByEmail(String email) {
        return jdbc.query(SELECT_CREDENTIALS, (rs, rowNum) -> new AuditorCredentials(
                        rs.getLong("id"),
                        rs.getString("password_hash"),
                        rs.getDate("expires_on").toLocalDate()), email)
                .stream()
                .findFirst();
    }

    @Override
    public boolean isDeleted(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(IS_DELETED, Boolean.class, userId));
    }

    @Override
    public void insert(long userId, String passwordHash, LocalDate expiresOn) {
        jdbc.update(INSERT_AUDITOR, userId, passwordHash, Date.valueOf(expiresOn));
    }

    @Override
    public void restore(long userId, String passwordHash, LocalDate expiresOn) {
        jdbc.update(RESTORE_AUDITOR, passwordHash, Date.valueOf(expiresOn), userId);
    }

    @Override
    public void updateExpiry(long userId, LocalDate expiresOn) {
        jdbc.update(UPDATE_EXPIRY, Date.valueOf(expiresOn), userId);
    }

    @Override
    public void updatePassword(long userId, String passwordHash) {
        jdbc.update(UPDATE_PASSWORD, passwordHash, userId);
    }

    @Override
    public void delete(long userId) {
        jdbc.update(DELETE_AUDITOR, userId);
    }
}
