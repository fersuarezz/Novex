package giis.ips.repository.audit;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.summary.FacilityOccupancyDto;
import giis.ips.domain.model.audit.summary.FeeStatusDto;
import giis.ips.domain.model.audit.summary.RepairStatsDto;
import giis.ips.domain.model.audit.summary.TicketStatsDto;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.service.audit.AuditSummaryDao;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class JdbcAuditSummaryDao implements AuditSummaryDao {

    private static final String CLOSED = "t.status = '" + TicketStatus.CLOSED.name() + "'";
    private static final String CLOSED_IN_RANGE = CLOSED + " AND t.closed_at >= ? AND t.closed_at < ?";

    /**
     * Cifras de un grupo de incidencias. Parámetros, en orden: los de {@link #metricArgs}. Las pendientes son las que
     * estaban sin cerrar al acabar el rango: abiertas hasta entonces y sin cerrar o cerradas después.
     */
    private static final String METRICS = "COALESCE(SUM(t.opened_on BETWEEN ? AND ?), 0) AS opened,"
            + " COALESCE(SUM(" + CLOSED_IN_RANGE + "), 0) AS closed,"
            + " COALESCE(SUM(t.opened_on <= ? AND (NOT " + CLOSED + " OR t.closed_at >= ?)), 0) AS pending,"
            + " AVG(CASE WHEN " + CLOSED_IN_RANGE
            + " THEN TIMESTAMPDIFF(SECOND, COALESCE(fe.created_at, CAST(t.opened_on AS DATETIME)), t.closed_at) END)"
            + " AS avg_seconds";

    /** Como en el dashboard, una incidencia se crea con su primer evento: {@code opened_on} solo guarda el día. */
    private static final String FROM_TICKETS = " FROM ticket t"
            + " LEFT JOIN (SELECT ticket_id, MIN(created_at) AS created_at FROM ticket_event GROUP BY ticket_id) fe"
            + " ON fe.ticket_id = t.id";

    private static final String HAS_ANY = " HAVING opened + closed + pending > 0";

    /** Fin real de una orden: el cierre a mano si fue antes de la estimación. */
    private static final String REPAIR_END = "LEAST(r.expected_end_at, COALESCE(r.closed_at, r.expected_end_at))";
    private static final String OPENED_IN_RANGE = "r.opened_at >= ? AND r.opened_at < ?";

    /** Cifras de un grupo de órdenes. Parámetros, en orden: los de {@link #repairArgs}. */
    private static final String REPAIR_METRICS = "COALESCE(SUM(" + OPENED_IN_RANGE + "), 0) AS opened,"
            + " COALESCE(SUM(IF(" + OPENED_IN_RANGE + ", r.estimated_hours, 0)), 0) AS hours,"
            + " COALESCE(SUM(" + REPAIR_END + " >= ? AND " + REPAIR_END + " < ? AND " + REPAIR_END + " <= ?), 0)"
            + " AS finished";

    private final JdbcTemplate jdbc;

    @Override
    public List<FeeStatusDto> feesByReceiptStatus(DateRange range) {
        return jdbc.query("SELECT r.status, COUNT(DISTINCT r.id) AS receipts, SUM(i.amount) AS amount"
                        + " FROM invoice i JOIN receipt r ON r.id = i.receipt_id JOIN `event` e ON e.id = i.event_id"
                        + " WHERE e.type = 'COURSE' AND i.value_date BETWEEN ? AND ?"
                        + " GROUP BY r.status",
                (rs, rowNum) -> new FeeStatusDto(ReceiptStatus.valueOf(rs.getString("status")),
                        rs.getLong("receipts"), rs.getBigDecimal("amount")),
                range.from(), range.to());
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // solo fragmentos fijos; los valores van como argumentos
    public TicketStatsDto ticketTotals(DateRange range, @Nullable TicketType type) {
        return jdbc.queryForObject("SELECT " + METRICS + FROM_TICKETS + " WHERE TRUE" + typeCondition(type),
                (rs, rowNum) -> stats(rs, null, ""),
                args(range, type));
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // solo fragmentos fijos; los valores van como argumentos
    public List<TicketStatsDto> ticketsByType(DateRange range, @Nullable TicketType type) {
        return jdbc.query("SELECT t.type, " + METRICS + FROM_TICKETS + " WHERE TRUE" + typeCondition(type)
                        + " GROUP BY t.type" + HAS_ANY + " ORDER BY t.type",
                (rs, rowNum) -> stats(rs, null, rs.getString("type")),
                args(range, type));
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // solo fragmentos fijos; los valores van como argumentos
    public List<TicketStatsDto> ticketsByFacility(DateRange range, @Nullable TicketType type) {
        return jdbc.query("SELECT f.id, f.name, " + METRICS + FROM_TICKETS + " JOIN facility f ON f.id = t.facility_id"
                        + " WHERE TRUE" + typeCondition(type)
                        + " GROUP BY f.id, f.name" + HAS_ANY + " ORDER BY f.name, f.id",
                (rs, rowNum) -> stats(rs, rs.getLong("id"), rs.getString("name")),
                args(range, type));
    }

    /** Lo que abre cada uno no cuenta aquí: la abre quien la reporta, no el asignado. */
    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // solo fragmentos fijos; los valores van como argumentos
    public List<TicketStatsDto> ticketsByAssignee(DateRange range, @Nullable TicketType type) {
        return jdbc.query("SELECT u.id, CONCAT(u.name, ' ', u.surname) AS name, " + METRICS + FROM_TICKETS
                        + " JOIN `user` u ON u.id = t.assignee_id"
                        + " WHERE TRUE" + typeCondition(type)
                        + " GROUP BY u.id, u.name, u.surname HAVING closed + pending > 0 ORDER BY u.name, u.surname, u.id",
                (rs, rowNum) -> {
                    TicketStatsDto stats = stats(rs, rs.getLong("id"), rs.getString("name"));
                    return new TicketStatsDto(stats.id(), stats.name(), 0, stats.closed(), stats.pending(),
                            stats.averageResolution());
                },
                args(range, type));
    }

    /**
     * Las reservas que cancela una reparación no quedan marcadas en la reserva: se cuentan en el registro de
     * auditoría, que guarda el nombre de la instalación (es único).
     */
    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // solo fragmentos fijos; los valores van como argumentos
    public List<RepairStatsDto> repairsByFacility(DateRange range, LocalDateTime now) {
        List<Object> args = new ArrayList<>(repairArgs(range, now));
        args.add(Timestamp.valueOf(range.fromDateTime()));
        args.add(Timestamp.valueOf(range.toExclusiveDateTime()));
        return jdbc.query("SELECT f.id, f.name, COALESCE(o.opened, 0) AS opened, COALESCE(o.hours, 0) AS hours,"
                        + " COALESCE(o.finished, 0) AS finished, COALESCE(c.cancelled, 0) AS cancelled"
                        + " FROM facility f"
                        + " LEFT JOIN (SELECT r.facility_id, " + REPAIR_METRICS + " FROM repair_order r"
                        + "   GROUP BY r.facility_id) o ON o.facility_id = f.id"
                        + " LEFT JOIN (SELECT JSON_VALUE(a.details, '$.facility') AS facility, COUNT(*) AS cancelled"
                        + "   FROM audit_log a WHERE a.action = '" + AuditAction.BOOKING_CANCELLED_BY_REPAIR.name() + "'"
                        + "   AND a.occurred_at >= ? AND a.occurred_at < ?"
                        + "   GROUP BY JSON_VALUE(a.details, '$.facility')) c ON c.facility = f.name"
                        + " WHERE COALESCE(o.opened, 0) + COALESCE(o.finished, 0) + COALESCE(c.cancelled, 0) > 0"
                        + " ORDER BY f.name, f.id",
                (rs, rowNum) -> repairStats(rs, rs.getLong("cancelled")),
                args.toArray());
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // solo fragmentos fijos; los valores van como argumentos
    public List<RepairStatsDto> repairsByEmployee(DateRange range, LocalDateTime now) {
        return jdbc.query("SELECT u.id, CONCAT(u.name, ' ', u.surname) AS name, " + REPAIR_METRICS
                        + " FROM repair_order r JOIN `user` u ON u.id = r.opened_by"
                        + " GROUP BY u.id, u.name, u.surname HAVING opened + finished > 0"
                        + " ORDER BY u.name, u.surname, u.id",
                (rs, rowNum) -> repairStats(rs, 0),
                repairArgs(range, now).toArray());
    }

    /**
     * Una hora cuenta como ocupada si tiene alguna reserva, vayan uno o varios socios: así se compara igual una
     * instalación de uso individual que una de grupo. Las reservas duran 1 o 2 horas ({@code chk_booking_duration}),
     * así que cada una ocupa su hora de inicio y, si dura dos, la siguiente.
     */
    @Override
    public List<FacilityOccupancyDto> bookingsByFacility(DateRange range) {
        String active = "b.status = '" + BookingStatus.ACTIVE.name() + "' AND b.reserved_at >= ? AND b.reserved_at < ?";
        Timestamp from = Timestamp.valueOf(range.fromDateTime());
        Timestamp to = Timestamp.valueOf(range.toExclusiveDateTime());
        return jdbc.query("SELECT f.id, f.name, f.type, ft.book_type, f.capacity,"
                        + " (SELECT COUNT(*) FROM booking b WHERE b.facility_id = f.id AND " + active + ") AS uses,"
                        + " (SELECT COUNT(DISTINCT b.reserved_at + INTERVAL h.n HOUR) FROM booking b"
                        + "   JOIN (SELECT 0 AS n UNION ALL SELECT 1) h ON h.n < b.duration_hours"
                        + "   WHERE b.facility_id = f.id AND " + active + ") AS occupied_hours"
                        + " FROM facility f JOIN facility_type ft ON ft.name = f.type"
                        + " WHERE ft.book_type <> '" + BookType.NONE.name() + "'"
                        + " ORDER BY f.name, f.id",
                (rs, rowNum) -> new FacilityOccupancyDto(rs.getLong("id"), rs.getString("name"), rs.getString("type"),
                        BookType.valueOf(rs.getString("book_type")), rs.getInt("capacity"), rs.getLong("uses"),
                        rs.getLong("occupied_hours"), null),
                from, to, from, to);
    }

    private static String typeCondition(@Nullable TicketType type) {
        return type == null ? "" : " AND t.type = ?";
    }

    /** Los de {@link #METRICS} y, si se filtra, el tipo. */
    private static Object[] args(DateRange range, @Nullable TicketType type) {
        List<Object> args = new ArrayList<>(metricArgs(range));
        if (type != null) {
            args.add(type.name());
        }
        return args.toArray();
    }

    private static List<Object> metricArgs(DateRange range) {
        Timestamp from = Timestamp.valueOf(range.fromDateTime());
        Timestamp to = Timestamp.valueOf(range.toExclusiveDateTime());
        return List.of(range.from(), range.to(), from, to, range.to(), to, from, to);
    }

    private static List<Object> repairArgs(DateRange range, LocalDateTime now) {
        Timestamp from = Timestamp.valueOf(range.fromDateTime());
        Timestamp to = Timestamp.valueOf(range.toExclusiveDateTime());
        return List.of(from, to, from, to, from, to, Timestamp.valueOf(now));
    }

    private static RepairStatsDto repairStats(ResultSet rs, long cancelledBookings) throws SQLException {
        return new RepairStatsDto(rs.getLong("id"), rs.getString("name"), rs.getLong("opened"), rs.getLong("hours"),
                rs.getLong("finished"), cancelledBookings);
    }

    private static TicketStatsDto stats(ResultSet rs, @Nullable Long id, String name) throws SQLException {
        double avgSeconds = rs.getDouble("avg_seconds");
        Duration average = rs.wasNull() ? null : Duration.ofSeconds(Math.round(avgSeconds));
        return new TicketStatsDto(id, Objects.requireNonNullElse(name, ""), rs.getLong("opened"),
                rs.getLong("closed"), rs.getLong("pending"), average);
    }
}
