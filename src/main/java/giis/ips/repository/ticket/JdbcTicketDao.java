package giis.ips.repository.ticket;

import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventType;
import giis.ips.service.ticket.TicketDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import org.springframework.jdbc.core.RowMapper;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcTicketDao implements TicketDao {

    private static final String SELECT_TICKETS =
            "SELECT id, type, status, opened_on, closed_at, facility_id, assignee_id FROM ticket";

    private static final String CREATED_REPORTED_OR_ASSIGNED_TO = "assignee_id = ? " +
            "OR EXISTS(SELECT 1 FROM ticket_event e WHERE e.ticket_id = ticket.id " +
            "AND e.actor_id = ? AND e.type IN ('" + TicketEventType.CREATED.name() + "', '"
            + TicketEventType.REPORTED.name() + "'))";

    private static final RowMapper<TicketEntity> ENTITY_MAPPER = (ResultSet rs, int rowNum) -> new TicketEntity(
            rs.getLong("id"),
            rs.getString("type"),
            rs.getString("status"),
            rs.getObject("opened_on", LocalDate.class),
            rs.getObject("closed_at", LocalDateTime.class),
            rs.getLong("facility_id"),
            rs.getObject("assignee_id", Long.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public Optional<TicketDto> findIfAlreadyReported(TicketType type, long facilityId) {
        return jdbc.query(SELECT_TICKETS + " WHERE facility_id = ? AND type = ? AND opened_on = CURDATE() AND is_open = TRUE",
                        ENTITY_MAPPER, facilityId, type.name())
                .stream()
                .map(this::toDto)
                .findAny();
    }

    @Override
    public Optional<TicketDto> findByPoolMeasurement(long poolMeasurementId) {
        return jdbc.query(SELECT_TICKETS + " WHERE id = (SELECT MIN(e.ticket_id) FROM ticket_event e"
                                + " WHERE e.pool_measurement_id = ?)",
                        ENTITY_MAPPER, poolMeasurementId)
                .stream()
                .map(this::toDto)
                .findFirst();
    }

    @Override
    public long create(TicketType type, long facilityId) {
        Long id = jdbc.queryForObject("INSERT INTO ticket (type, facility_id) values (?, ?) RETURNING id",
                Long.class, type.name(), facilityId);
        return Objects.requireNonNull(id, "INSERT into ticket returned a null id");
    }

    @Override
    public boolean hasOpen(TicketType type, long facilityId) {
        Boolean open = jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM ticket WHERE facility_id = ? AND type = ?"
                + " AND status <> '" + TicketStatus.CLOSED.name() + "')", Boolean.class, facilityId, type.name());
        return Boolean.TRUE.equals(open);
    }

    @Override
    public List<TicketDto> fetchTicketsCreatedReportedOrAssignedTo(long employeeId) {
        return jdbc.query(SELECT_TICKETS + " WHERE " + CREATED_REPORTED_OR_ASSIGNED_TO
                        + " ORDER BY opened_on DESC, id DESC",
                ENTITY_MAPPER, employeeId, employeeId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<TicketDto> fetchAllTickets() {
        return jdbc.query(SELECT_TICKETS + " ORDER BY opened_on DESC, id DESC", ENTITY_MAPPER)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<TicketDto> fetchOpenAssignedTo(long employeeId) {
        return jdbc.query(SELECT_TICKETS + " WHERE assignee_id = ? AND status <> '" + TicketStatus.CLOSED.name()
                        + "' ORDER BY id", ENTITY_MAPPER, employeeId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<TicketDto> fetchTicketIfCreatedReportedOrAssignedTo(long employeeId, long ticketId) {
        return jdbc.query(SELECT_TICKETS + " WHERE id = ? AND (" + CREATED_REPORTED_OR_ASSIGNED_TO + ")",
                ENTITY_MAPPER, ticketId, employeeId, employeeId)
                .stream()
                .findAny()
                .map(this::toDto);
    }

    @Override
    public Optional<TicketDto> fetchTicket(long ticketId) {
        return jdbc.query(SELECT_TICKETS + " WHERE id = ?", ENTITY_MAPPER, ticketId)
                .stream()
                .findAny()
                .map(this::toDto);
    }

    @Override
    public int assignTo(long ticketId, long employeeId) {
        return jdbc.update("UPDATE ticket SET assignee_id = ?, status = '" + TicketStatus.ASSIGNED.name() + "' WHERE id = ?", employeeId, ticketId);
    }

    @Override
    public int unAssign(long ticketId) {
        return jdbc.update("UPDATE ticket SET assignee_id = NULL, status = '" + TicketStatus.OPEN.name() + "' WHERE id = ?", ticketId);
    }

    @Override
    public boolean isAssignedTo(long ticketId, long employeeId) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM ticket WHERE assignee_id = ? AND id = ?)", Boolean.class, employeeId, ticketId)
        );
    }

    @Override
    public int changeStatus(long ticketId, TicketStatus ticketStatus) {
        String sql = ticketStatus == TicketStatus.CLOSED
                ? "UPDATE ticket SET status = ?, closed_at = CURRENT_TIMESTAMP WHERE id = ?"
                : "UPDATE ticket SET status = ? WHERE id = ?";
        return jdbc.update(sql, ticketStatus.name(), ticketId);
    }

    private TicketDto toDto(TicketEntity entity) {
        return new TicketDto(
                entity.id(),
                TicketType.valueOf(entity.type()),
                TicketStatus.valueOf(entity.status()),
                entity.openedOn(),
                entity.closedAt(),
                entity.facilityId(),
                entity.assigneeId()
        );
    }
}
