package giis.ips.repository.absence;

import giis.ips.domain.model.absence.*;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.service.absence.AbsenceRequestDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcAbsenceRequestDao implements AbsenceRequestDao {

    private static final String SELECT_ABSENCES =
            "SELECT id, type, startDate, endDate, days, status, resolution_reason, created_at, resolved_at, "
                    + "requester_id, approver_id FROM absence_request";
    private static final String EXISTS_ABSENCE =
            "SELECT EXISTS(SELECT 1 FROM absence_request WHERE requester_id = ? AND status IN (%s) "
                    + "AND startDate <= ? AND endDate >= ?)";
    private static final String INSERT_ABSENCE =
            "INSERT INTO absence_request (type, startDate, endDate, days, status, resolution_reason, resolved_at, requester_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final RowMapper<AbsenceRequestDto> MAPPER = (rs, i) -> new AbsenceRequestDto(
            rs.getLong("id"),
            AbsenceType.valueOf(rs.getString("type")),
            rs.getObject("startDate", LocalDate.class),
            rs.getObject("endDate", LocalDate.class),
            rs.getInt("days"),
            AbsenceStatus.valueOf(rs.getString("status")),
            rs.getString("resolution_reason"),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("resolved_at", LocalDateTime.class),
            rs.getLong("requester_id"),
            rs.getObject("approver_id", Long.class));

    private static final RowMapper<PendingAbsenceDto> PENDING_MAPPER = (rs, i) -> new PendingAbsenceDto(
            MAPPER.mapRow(rs, i),
            new EmployeeDto(rs.getLong("requester_id"),
                    rs.getString("nif"), rs.getString("name"),
                    rs.getString("surname"),
                    rs.getString("email"),
                    null,
                    rs.getObject("team_id", Long.class)),
                    rs.getString("team_name"));

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public List<AbsenceRequestDto> findApprovedCovering(LocalDate date) {
        return jdbc.query(SELECT_ABSENCES
                + " WHERE status = ? AND startDate <= ? AND endDate >= ?",
                MAPPER, AbsenceStatus.APPROVED.name(), date, date);
    }

    @Override
    public List<AbsenceRequestDto> findOverlapping(Collection<Long> userIds, AbsenceStatus status,
                                                   LocalDate start, LocalDate end) {
        if (userIds.isEmpty()) return List.of();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("userIds", userIds)
                .addValue("status", status.name())
                .addValue("start", start)
                .addValue("end", end);
        return namedJdbc.query(SELECT_ABSENCES
                + " WHERE status = :status"
                + " AND requester_id IN (:userIds)"
                + " AND startDate <= :end"
                + " AND endDate >= :start", params, MAPPER);
    }

    @Override
    public boolean hasApprovedCovering(long userId, LocalDate date) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                String.format(EXISTS_ABSENCE, "?"), Boolean.class,
                userId, AbsenceStatus.APPROVED.name(), date, date));
    }

    @Override
    public boolean existsOverlap(long userId, LocalDate start, LocalDate end) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                String.format(EXISTS_ABSENCE, "?, ?"), Boolean.class,
                userId, AbsenceStatus.PENDING.name(), AbsenceStatus.APPROVED.name(), end, start));
    }

    @Override
    public int usedDays(long userId, AbsenceType type, AbsencePeriod period) {
        Integer n = jdbc.queryForObject("SELECT COALESCE(SUM(days), 0) FROM absence_request"
                        + " WHERE requester_id = ? AND type = ?"
                        + " AND status IN (?, ?)"
                        + " AND startDate BETWEEN ? AND ?",
                Integer.class, userId, type.name(), AbsenceStatus.PENDING.name(), AbsenceStatus.APPROVED.name(),
                period.start(), period.end());
        return n == null ? 0 : n;
    }

    @Override
    public List<AbsenceRequestDto> findByRequester(long userId) {
        return jdbc.query(SELECT_ABSENCES + " WHERE requester_id = ? ORDER BY startDate DESC", MAPPER, userId);
    }

    @Override
    public Optional<AbsenceRequestDto> findById(long id) {
        return jdbc.query(SELECT_ABSENCES + " WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<PendingAbsenceDto> findPending() {
        return jdbc.query("SELECT a.id, a.type, a.startDate, a.endDate, a.days, a.status, a.resolution_reason,"
                + " a.created_at, a.resolved_at, a.requester_id, a.approver_id,"
                + " u.nif, u.name, u.surname, u.email, e.team_id, t.name AS team_name"
                + " FROM absence_request a"
                + " JOIN `user` u ON u.id = a.requester_id"
                + " JOIN employee e ON e.id = u.id"
                + " LEFT JOIN team t ON t.id = e.team_id"
                + " WHERE a.status = ? AND u.active = TRUE"
                + " ORDER BY a.startDate", PENDING_MAPPER, AbsenceStatus.PENDING.name());
    }

    @Override
    public boolean cancel(long id, long requesterId) {
        return jdbc.update("UPDATE absence_request SET status = ?"
                + " WHERE id = ? AND requester_id = ? AND status = ?",
                AbsenceStatus.CANCELLED.name(), id, requesterId, AbsenceStatus.PENDING.name()) == 1;
    }

    @Override
    public boolean resolve(long id, AbsenceStatus status, String reason, Long approverId) {
        return jdbc.update("UPDATE absence_request"
                + " SET status = ?, resolution_reason = ?, approver_id = ?, resolved_at = CURRENT_TIMESTAMP"
                + " WHERE id = ? AND status = ?",
                status.name(), reason, approverId, id, AbsenceStatus.PENDING.name()) == 1;
    }

    @Override
    public long insert(NewAbsenceRequestDto dto, int days, AbsenceStatus status, String reason) {
        KeyHolder keys = new GeneratedKeyHolder();
        LocalDateTime resolvedAt = status == AbsenceStatus.REJECTED ? LocalDateTime.now() : null;
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(INSERT_ABSENCE, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, dto.type().name());
            ps.setObject(2, dto.startDate());
            ps.setObject(3, dto.endDate());
            ps.setInt(4, days);
            ps.setString(5, status.name());
            ps.setString(6, reason);
            ps.setObject(7, resolvedAt);
            ps.setLong(8, dto.userId());
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }
}
