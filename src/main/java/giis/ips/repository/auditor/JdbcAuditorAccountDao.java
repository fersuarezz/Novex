package giis.ips.repository.auditor;

import giis.ips.domain.model.auditor.AuditorAccountDto;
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
                    + " u.password_hash IS NOT NULL AS has_password"
                    + " FROM auditor a JOIN `user` u ON u.id = a.id"
                    + " WHERE a.deleted_at IS NULL";
    private static final String INSERT_AUDITOR =
            "INSERT INTO auditor (id, expires_on) VALUES (?, ?)";
    private static final String IS_DELETED =
            "SELECT EXISTS(SELECT 1 FROM auditor WHERE id = ? AND deleted_at IS NOT NULL)";
    private static final String RESTORE_AUDITOR =
            "UPDATE auditor SET deleted_at = NULL, expires_on = ? WHERE id = ?";
    private static final String UPDATE_EXPIRY =
            "UPDATE auditor SET expires_on = ? WHERE id = ?";
    private static final String DELETE_AUDITOR =
            "UPDATE auditor SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?";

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
    public boolean isDeleted(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(IS_DELETED, Boolean.class, userId));
    }

    @Override
    public void insert(long userId, LocalDate expiresOn) {
        jdbc.update(INSERT_AUDITOR, userId, Date.valueOf(expiresOn));
    }

    @Override
    public void restore(long userId, LocalDate expiresOn) {
        jdbc.update(RESTORE_AUDITOR, Date.valueOf(expiresOn), userId);
    }

    @Override
    public void updateExpiry(long userId, LocalDate expiresOn) {
        jdbc.update(UPDATE_EXPIRY, Date.valueOf(expiresOn), userId);
    }

    @Override
    public void delete(long userId) {
        jdbc.update(DELETE_AUDITOR, userId);
    }
}
