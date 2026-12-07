package giis.ips.repository.user;

import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserCredentials;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.user.UserIdentity;
import giis.ips.service.user.UserDao;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class JdbcUserDao implements UserDao {

    private static final String SELECT_USERS = "SELECT u.id, u.name, u.surname, u.active FROM `user` u";
    private static final String SELECT_ROLES =
            "SELECT 'ADMIN' FROM admin WHERE id = ?"
                    + " UNION ALL SELECT 'EMPLOYEE' FROM employee WHERE id = ?"
                    + " UNION ALL SELECT 'CLIENT' FROM client WHERE id = ? AND deleted_at IS NULL"
                    + " UNION ALL SELECT 'AUDITOR' FROM auditor WHERE id = ? AND deleted_at IS NULL AND expires_on >= ?";
    private static final String SELECT_CREDENTIALS_BY_EMAIL =
            "SELECT id, password_hash FROM `user` WHERE email = ? AND active = TRUE AND password_hash IS NOT NULL";
    private static final String SELECT_PASSWORD_HASH = "SELECT password_hash FROM `user` WHERE id = ?";
    private static final String UPDATE_PASSWORD = "UPDATE `user` SET password_hash = ? WHERE id = ?";
    private static final String EXISTS_USER =
            "SELECT EXISTS(SELECT 1 FROM `user` WHERE %s = ?)";
    private static final String IS_ACTIVE_ADMIN =
            "SELECT EXISTS(SELECT 1 FROM `user` u JOIN admin a ON a.id = u.id WHERE u.id = ? AND u.active = true)";
    private static final String INSERT_USER =
            "INSERT INTO `user` (nif, name, surname, email, active) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_IDENTITY_BY_NIF = "SELECT id, email, active FROM `user` WHERE nif = ?";
    private static final String ANONYMIZE_USER =
            "UPDATE `user` SET nif = CONCAT('BAJA-', id), name = 'Socio', surname = 'dado de baja',"
                    + " email = CONCAT('baja-', id, '@baja.invalid'), active = false, password_hash = NULL WHERE id = ?";
    private static final String DEACTIVATE_USER =
            "UPDATE `user` SET active = false WHERE id = ?";
    private static final String ACTIVATE_USER =
            "UPDATE `user` SET active = true WHERE id = ?";
    private static final String UPDATE_USER =
            "UPDATE `user` SET nif = ?, name = ?, surname = ?, email = ? WHERE id = ?";

    private static final String NIF_CONSTRAINT = "uq_user_nif";

    private static final RowMapper<UserEntity> ENTITY_MAPPER = (rs, rowNum) -> new UserEntity(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getString("surname"),
            rs.getBoolean("active")
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    private final Clock clock;

    public JdbcUserDao(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc, Clock clock) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
        this.clock = clock;
    }

    @Override
    public List<UserDto> getAllActive() {
        return jdbc.query(SELECT_USERS + " WHERE u.active = true", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<UserDto> getById(long id) {
        return jdbc.query(SELECT_USERS + " WHERE u.id = ?", ENTITY_MAPPER, id)
                .stream()
                .map(this::toDto)
                .findFirst();
    }

    @Override
    public List<UserDto> getByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return namedJdbc.query(SELECT_USERS + " WHERE u.id IN (:ids)", Map.of("ids", ids), ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public boolean existsByNif(String nif) {
        return Boolean.TRUE.equals(jdbc.queryForObject(String.format(EXISTS_USER, "nif"), Boolean.class, nif));
    }

    @Override
    public boolean existsByEmail(String email) {
        return Boolean.TRUE.equals(jdbc.queryForObject(String.format(EXISTS_USER, "email"), Boolean.class, email));
    }

    @Override
    public Optional<UserIdentity> findByNif(String nif) {
        return jdbc.query(SELECT_IDENTITY_BY_NIF,
                        (rs, rowNum) -> new UserIdentity(rs.getLong("id"), rs.getString("email"), rs.getBoolean("active")),
                        nif)
                .stream()
                .findFirst();
    }

    @Override
    public long create(NewUserDto newUser) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbc.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(INSERT_USER, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, newUser.nif());
                ps.setString(2, newUser.name());
                ps.setString(3, newUser.surname());
                ps.setString(4, newUser.email());
                ps.setBoolean(5, newUser.active());
                return ps;
            }, keyHolder);
        } catch (DuplicateKeyException e) {
            throw translate(e);
        }
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    @Override
    public void deactivate(long userId) {
        jdbc.update(DEACTIVATE_USER, userId);
    }

    @Override
    public void anonymize(long userId) {
        jdbc.update(ANONYMIZE_USER, userId);
    }

    @Override
    public void update(long userId, UpdateUserDto user) {
        try {
            jdbc.update(UPDATE_USER, user.nif(), user.name(), user.surname(), user.email(), userId);
        } catch (DuplicateKeyException e) {
            throw translate(e);
        }
    }

    @Override
    public boolean isAdmin(long userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(IS_ACTIVE_ADMIN, Boolean.class, userId));
    }

    @Override
    public Set<Role> getRoles(long userId) {
        return jdbc.queryForList(SELECT_ROLES, String.class, userId, userId, userId, userId,
                        Date.valueOf(LocalDate.now(clock)))
                .stream()
                .map(Role::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Role.class)));
    }

    @Override
    public Optional<UserCredentials> findCredentialsByEmail(String email) {
        return jdbc.query(SELECT_CREDENTIALS_BY_EMAIL,
                        (rs, rowNum) -> new UserCredentials(rs.getLong("id"), rs.getString("password_hash")), email)
                .stream()
                .findFirst();
    }

    @Override
    public Optional<String> findPasswordHash(long userId) {
        return jdbc.query(SELECT_PASSWORD_HASH, (rs, rowNum) -> rs.getString("password_hash"), userId)
                .stream()
                .filter(Objects::nonNull)
                .findFirst();
    }

    @Override
    public void setPassword(long userId, String passwordHash) {
        jdbc.update(UPDATE_PASSWORD, passwordHash, userId);
    }

    @Override
    public void activate(long userId) {
        jdbc.update(ACTIVATE_USER, userId);
    }

    private RuntimeException translate(DuplicateKeyException e) {
        String message = e.getMessage();
        if (message != null && message.contains(NIF_CONSTRAINT))
            return new DuplicateNifException(e);
        return new DuplicateEmailException(e);
    }

    private UserDto toDto(UserEntity entity) {
        return new UserDto(
                entity.id(),
                entity.name(),
                entity.surname(),
                entity.active()
        );
    }
}
