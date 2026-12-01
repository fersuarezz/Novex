package giis.ips.repository.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.event.*;
import giis.ips.service.ticket.TicketEventDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Repository
@RequiredArgsConstructor
public class JdbcTicketEventDao implements TicketEventDao {

    private static final String SELECT_EVENTS =
            "SELECT id, type, from_status, to_status, comment, created_at, ticket_id, actor_id,"
                    + " previous_assignee_id, new_assignee_id, pool_measurement_id, repair_starts_at, repair_ends_at,"
                    + " repair_hours FROM ticket_event";

    private static final RowMapper<TicketEventEntity> ENTITY_MAPPER = (ResultSet rs, int rowNum) -> new TicketEventEntity(
            rs.getLong("id"),
            rs.getString("type"),
            rs.getString("from_status"),
            rs.getString("to_status"),
            rs.getString("comment"),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getLong("ticket_id"),
            rs.getObject("actor_id", Long.class),
            rs.getObject("previous_assignee_id", Long.class),
            rs.getObject("new_assignee_id", Long.class),
            rs.getObject("pool_measurement_id", Long.class),
            rs.getObject("repair_starts_at", LocalDateTime.class),
            rs.getObject("repair_ends_at", LocalDateTime.class),
            rs.getObject("repair_hours", Integer.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public long newCreated(NewCreatedEventDto event) {
        return insert(TicketEventType.CREATED, null, TicketStatus.OPEN, event.comment(),
                event.ticketId(), event.actorId(), null, null, event.poolMeasurementId(), null, null, null);
    }

    @Override
    public long newReported(NewReportedEventDto event) {
        return insert(TicketEventType.REPORTED, event.status(), event.status(), event.comment(),
                event.ticketId(), event.actorId(), null, null, event.poolMeasurementId(), null, null, null);
    }

    @Override
    public long newCommented(NewCommentedEventDto event) {
        return insert(TicketEventType.COMMENTED, event.from(), event.to(), event.comment(),
                event.ticketId(), event.actorId(), null, null, null, null, null, null);
    }

    @Override
    public long newAssigned(NewAssignedEventDto event) {
        return insert(TicketEventType.ASSIGNED, event.from(), TicketStatus.ASSIGNED, null,
                event.ticketId(), event.actorId(), event.previousAssigneeId(), event.newAssigneeId(), null, null, null, null);
    }

    @Override
    public long newUnassigned(NewUnassignedEventDto event) {
        return insert(TicketEventType.ASSIGNED, event.from(), TicketStatus.OPEN, null,
                event.ticketId(), event.actorId(), event.previousAssigneeId(), null, null, null, null, null);
    }

    @Override
    public long newClosed(NewClosedEventDto event) {
        return insert(TicketEventType.CLOSED, event.from(), TicketStatus.CLOSED, null,
                event.ticketId(), event.actorId(), null, null, null, null, null, null);
    }

    @Override
    public long newInfoRequested(NewInfoRequestedEventDto event) {
        return insert(TicketEventType.STATUS_CHANGED, event.from(), TicketStatus.PENDING_RESPONSE, null,
                event.ticketId(), event.actorId(), null, null, null, null, null, null);
    }

    @Override
    public long newInfoAnswered(NewInfoAnsweredEventDto event) {
        return insert(TicketEventType.STATUS_CHANGED, event.from(), TicketStatus.ASSIGNED, null,
                event.ticketId(), event.actorId(), null, null, null, null, null, null);
    }

    @Override
    public long newStatusChanged(NewStatusChangedEventDto event) {
        return insert(TicketEventType.STATUS_CHANGED, event.from(), event.to(), null,
                event.ticketId(), event.actorId(), null, null, null, null, null, null);
    }

    @Override
    public long newRepairOpened(NewRepairOpenedEventDto event) {
        return insert(TicketEventType.REPAIR_OPENED, event.status(), event.status(), event.actions(),
                event.ticketId(), event.actorId(), null, null, null,
                event.startsAt(), event.expectedEndAt(), event.estimatedHours());
    }

    @Override
    public long newRepairExtended(NewRepairExtendedEventDto event) {
        return insert(TicketEventType.REPAIR_EXTENDED, event.status(), event.status(), null,
                event.ticketId(), event.actorId(), null, null, null,
                event.startsAt(), event.expectedEndAt(), event.estimatedHours());
    }

    @Override
    public long newRepairClosed(NewRepairClosedEventDto event) {
        return insert(TicketEventType.REPAIR_CLOSED, event.status(), event.status(), null,
                event.ticketId(), event.actorId(), null, null, null,
                event.startsAt(), event.closedAt(), null);
    }

    @Override
    public List<TicketEventDto> getLinkedTo(long ticketId) {
        return jdbc.query(SELECT_EVENTS + " WHERE ticket_id = ? ORDER BY created_at, id", ENTITY_MAPPER, ticketId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<TicketEventDto> getCreationEvent(long ticketId) {
        return jdbc.query(SELECT_EVENTS + " WHERE type = 'CREATED' AND ticket_id = ?", ENTITY_MAPPER, ticketId)
                .stream()
                .findAny()
                .map(this::toDto);
    }

    @Override
    public boolean isReporter(long ticketId, long employeeId) {
        Boolean exists = jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM ticket_event WHERE ticket_id = ? AND actor_id = ? AND type IN ('CREATED', 'REPORTED'))",
                Boolean.class, ticketId, employeeId);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public Set<Long> fetchTicketIdsReportedBy(long employeeId) {
        return Set.copyOf(jdbc.queryForList(
                "SELECT DISTINCT ticket_id FROM ticket_event WHERE actor_id = ? AND type IN ('CREATED', 'REPORTED')",
                Long.class, employeeId));
    }

    private long insert(TicketEventType type, TicketStatus from, TicketStatus to, String comment,
                        long ticketId, Long actorId, Long previousAssigneeId, Long newAssigneeId,
                        Long poolMeasurementId, LocalDateTime repairStartsAt, LocalDateTime repairEndsAt,
                        Integer repairHours) {
        Long id = jdbc.queryForObject("""
                        INSERT INTO ticket_event (type, from_status, to_status, comment, ticket_id, actor_id,
                                                  previous_assignee_id, new_assignee_id, pool_measurement_id,
                                                  repair_starts_at, repair_ends_at, repair_hours)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""",
                Long.class,
                type.name(), nameOf(from), nameOf(to), comment,
                ticketId, actorId,
                previousAssigneeId, newAssigneeId, poolMeasurementId,
                repairStartsAt, repairEndsAt, repairHours);
        return Objects.requireNonNull(id, "INSERT into ticket_event returned a null id");
    }

    private TicketEventDto toDto(TicketEventEntity entity) {
        return new TicketEventDto(
                entity.id(),
                TicketEventType.valueOf(entity.type()),
                statusOf(entity.fromStatus()),
                statusOf(entity.toStatus()),
                entity.comment(),
                entity.createdAt(),
                entity.ticketId(),
                entity.actorId(),
                entity.previousAssigneeId(),
                entity.newAssigneeId(),
                entity.poolMeasurementId(),
                entity.repairStartsAt(),
                entity.repairEndsAt(),
                entity.repairHours()
        );
    }

    private static String nameOf(TicketStatus status) {
        return status == null ? null : status.name();
    }

    private static TicketStatus statusOf(String name) {
        return name == null ? null : TicketStatus.valueOf(name);
    }
}
