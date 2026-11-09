package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.OpenedTicketsDto;
import giis.ips.domain.model.dashboard.TicketResolutionStatsDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.service.dashboard.TicketStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class JdbcTicketStatsDao implements TicketStatsDao {

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public Map<TicketStatus, Long> countByStatus(DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        Map<TicketStatus, Long> countByStatus = new EnumMap<>(TicketStatus.class);
        jdbc.query("SELECT t.status, COUNT(*) AS total FROM ticket t JOIN facility f ON f.id = t.facility_id"
                        + " WHERE TRUE" + where.sql() + " GROUP BY t.status",
                rs -> {
                    countByStatus.put(TicketStatus.valueOf(rs.getString("status")), rs.getLong("total"));
                }, where.argsAfter());
        return countByStatus;
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public List<OpenedTicketsDto> openedByDay(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        String closed = "t.status = '" + TicketStatus.CLOSED.name() + "'";
        return jdbc.query("SELECT t.opened_on AS day,"
                        + " SUM(CASE WHEN " + closed + " THEN 0 ELSE 1 END) AS unresolved,"
                        + " SUM(CASE WHEN " + closed + " THEN 1 ELSE 0 END) AS closed"
                        + " FROM ticket t JOIN facility f ON f.id = t.facility_id"
                        + " WHERE t.opened_on BETWEEN ? AND ?" + where.sql()
                        + " GROUP BY t.opened_on ORDER BY t.opened_on",
                (rs, rowNum) -> new OpenedTicketsDto(
                        rs.getObject("day", LocalDate.class),
                        rs.getLong("unresolved"),
                        rs.getLong("closed")),
                where.argsAfter(range.from(), range.to()));
    }

    /**
     * El instante de creación es el del primer evento del ticket: {@code opened_on} solo guarda el día y se usa
     * únicamente si el ticket no tuviera eventos.
     */
    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public TicketResolutionStatsDto resolutionStatsClosedIn(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        String sql = "SELECT COUNT(*) AS closed_count,"
                + " AVG(TIMESTAMPDIFF(SECOND, COALESCE(first_event.created_at, CAST(t.opened_on AS DATETIME)), t.closed_at)) AS avg_seconds"
                + " FROM ticket t JOIN facility f ON f.id = t.facility_id"
                + " LEFT JOIN (SELECT ticket_id, MIN(created_at) AS created_at FROM ticket_event GROUP BY ticket_id) first_event"
                + " ON first_event.ticket_id = t.id"
                + " WHERE t.status = '" + TicketStatus.CLOSED.name() + "' AND t.closed_at >= ? AND t.closed_at < ?"
                + where.sql();
        return jdbc.queryForObject(sql, (rs, rowNum) -> {
            double avgSeconds = rs.getDouble("avg_seconds");
            Duration average = rs.wasNull() ? null : Duration.ofSeconds(Math.round(avgSeconds));
            return new TicketResolutionStatsDto(rs.getLong("closed_count"), average);
        }, where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
    }
}
