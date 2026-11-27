package giis.ips.repository.audit;

import giis.ips.domain.model.audit.ActorRole;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditEntity;
import giis.ips.domain.model.audit.AuditEntryDto;
import giis.ips.domain.model.audit.AuditFilter;
import giis.ips.domain.model.audit.AuditModule;
import giis.ips.domain.model.audit.AuditSortField;
import giis.ips.domain.model.audit.NewAuditEntry;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.audit.AuditDao;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.cfg.JsonNodeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Solo inserta y consulta: la tabla tiene disparadores que rechazan cualquier UPDATE o DELETE. Los roles se guardan
 * separados por comas para poder filtrar con {@code FIND_IN_SET}.
 */
@Repository
@RequiredArgsConstructor
public class JdbcAuditDao implements AuditDao {

    /** Los decimales se leen tal cual (33.60, no 33.6): son importes. */
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES)
            .build();

    private static final String INSERT = "INSERT INTO audit_log (occurred_at, actor_id, actor_name, actor_roles,"
            + " module, action, entity_type, entity_id, details) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT = "SELECT a.id, a.occurred_at, a.actor_id, a.actor_name, a.actor_roles,"
            + " a.module, a.action, a.entity_type, a.entity_id, a.details FROM audit_log a";
    /** Desempate de cualquier orden: de la más reciente a la más antigua. */
    private static final String TIE_BREAK = "a.occurred_at DESC, a.id DESC";

    private static final RowMapper<AuditEntryDto> MAPPER_ROW = (rs, rowNum) -> new AuditEntryDto(
            rs.getLong("id"),
            rs.getObject("occurred_at", LocalDateTime.class),
            rs.getObject("actor_id", Long.class),
            rs.getString("actor_name"),
            roles(rs.getString("actor_roles")),
            AuditModule.valueOf(rs.getString("module")),
            AuditAction.valueOf(rs.getString("action")),
            AuditEntity.valueOf(rs.getString("entity_type")),
            rs.getObject("entity_id", Long.class),
            details(rs.getString("details")));

    private final JdbcTemplate jdbc;

    @Override
    public long insert(NewAuditEntry entry) {
        String roles = entry.actorRoles().stream().map(Enum::name).collect(Collectors.joining(","));
        String details = entry.details().isEmpty() ? null : MAPPER.writeValueAsString(entry.details().asMap());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS);
            ps.setTimestamp(1, Timestamp.valueOf(entry.occurredAt()));
            setNullableLong(ps, 2, entry.actorId());
            ps.setString(3, entry.actorName());
            ps.setString(4, roles);
            ps.setString(5, entry.action().module().name());
            ps.setString(6, entry.action().name());
            ps.setString(7, entry.action().entity().name());
            setNullableLong(ps, 8, entry.entityId());
            ps.setString(9, details);
            return ps;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where y orderBy solo llevan fragmentos fijos; los valores van como argumentos
    public Page<AuditEntryDto> find(AuditFilter filter, Pageable pageable) {
        Where where = Where.of(filter);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM audit_log a" + where.sql(), Long.class,
                where.args().toArray());
        List<Object> args = new ArrayList<>(where.args());
        args.add(pageable.getPageSize());
        args.add(pageable.getOffset());
        List<AuditEntryDto> content = jdbc.query(SELECT + where.sql() + orderBy(pageable.getSort())
                + " LIMIT ? OFFSET ?", MAPPER_ROW, args.toArray());
        return new PageImpl<>(content, pageable, Objects.requireNonNull(total));
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where y orderBy solo llevan fragmentos fijos; los valores van como argumentos
    public List<AuditEntryDto> findAll(AuditFilter filter, Sort sort) {
        Where where = Where.of(filter);
        return jdbc.query(SELECT + where.sql() + orderBy(sort), MAPPER_ROW, where.args().toArray());
    }

    @Override
    public List<UserDto> findActors() {
        return jdbc.query("SELECT u.id, u.name, u.surname, u.active FROM `user` u"
                        + " WHERE EXISTS (SELECT 1 FROM audit_log a WHERE a.actor_id = u.id)"
                        + " ORDER BY u.name, u.surname, u.id",
                (rs, rowNum) -> new UserDto(rs.getLong("id"), rs.getString("name"), rs.getString("surname"),
                        rs.getBoolean("active")));
    }

    @Override
    public List<UserDto> findPeople() {
        // Los nombres anteriores van enteros en name: quien se da de baja o cambia de nombre sigue apareciendo con
        // el antiguo en las acciones ya registradas
        return jdbc.query("SELECT u.id, u.name, u.surname, u.active FROM `user` u"
                        + " UNION ALL SELECT DISTINCT u.id, a.actor_name, '', u.active FROM audit_log a"
                        + " JOIN `user` u ON u.id = a.actor_id WHERE a.actor_name <> CONCAT(u.name, ' ', u.surname)"
                        + " ORDER BY id",
                (rs, rowNum) -> new UserDto(rs.getLong("id"), rs.getString("name"), rs.getString("surname"),
                        rs.getBoolean("active")));
    }

    /**
     * Solo las columnas de {@link AuditSortField}: el nombre que llega en la URL nunca se mete en el SQL. El módulo se
     * ordena como se declara (es un ENUM) y el usuario pone el sistema delante.
     */
    static String orderBy(Sort sort) {
        List<String> parts = new ArrayList<>();
        for (Sort.Order order : sort) {
            Optional<AuditSortField> field = AuditSortField.ofProperty(order.getProperty());
            if (field.isEmpty()) {
                continue;
            }
            String direction = order.isAscending() ? " ASC" : " DESC";
            switch (field.get()) {
                case OCCURRED_AT -> {
                    // Dos del mismo segundo, en el orden en que se hicieron
                    parts.add("a.occurred_at" + direction);
                    parts.add("a.id" + direction);
                }
                case ACTOR -> parts.add("COALESCE(a.actor_name, '')" + direction);
                case MODULE -> parts.add("a.module" + direction);
                case ACTION -> parts.add("a.action" + direction);
                case ENTITY -> {
                    parts.add("a.entity_type" + direction);
                    parts.add("a.entity_id" + direction);
                }
            }
        }
        parts.add(TIE_BREAK);
        return " ORDER BY " + String.join(", ", parts);
    }

    private static List<ActorRole> roles(String roles) {
        return Arrays.stream(roles.split(","))
                .filter(role -> !role.isBlank())
                .map(ActorRole::valueOf)
                .toList();
    }

    /** Cada dato como texto; las listas, separadas por comas. */
    private static Map<String, String> details(String json) {
        Map<String, String> details = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return details;
        }
        JsonNode root = MAPPER.readTree(json);
        for (Map.Entry<String, JsonNode> field : root.properties()) {
            JsonNode value = field.getValue();
            if (value == null || value.isNull()) {
                continue;
            }
            details.put(field.getKey(), value.isArray()
                    ? StreamSupport.stream(value.spliterator(), false).map(JsonNode::asString)
                            .collect(Collectors.joining(", "))
                    : value.asString());
        }
        return details;
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long value) throws java.sql.SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    /** Condiciones con parámetros; {@code sql} empieza por " WHERE" o está vacío. */
    private record Where(String sql, List<Object> args) {

        static Where of(AuditFilter filter) {
            List<String> conditions = new ArrayList<>();
            List<Object> args = new ArrayList<>();
            if (filter.from() != null) {
                conditions.add("a.occurred_at >= ?");
                args.add(Timestamp.valueOf(filter.from().atStartOfDay()));
            }
            if (filter.to() != null) {
                conditions.add("a.occurred_at < ?");
                args.add(Timestamp.valueOf(filter.to().plusDays(1).atStartOfDay()));
            }
            if (filter.actorId() != null) {
                conditions.add("a.actor_id = ?");
                args.add(filter.actorId());
            }
            if (filter.role() != null) {
                conditions.add("FIND_IN_SET(?, a.actor_roles) > 0");
                args.add(filter.role().name());
            }
            if (filter.module() != null) {
                conditions.add("a.module = ?");
                args.add(filter.module().name());
            }
            if (filter.action() != null) {
                conditions.add("a.action = ?");
                args.add(filter.action().name());
            }
            return new Where(conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions), args);
        }
    }
}
