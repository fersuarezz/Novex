package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;

import java.time.LocalDateTime;

public record TicketEventDto(
        long id,
        TicketEventType type,
        TicketStatus from,
        TicketStatus to,
        String comment,
        LocalDateTime createdAt,
        long ticketId,
        Long actorId,
        Long previousAssigneeId,
        Long newAssigneeId,
        Long poolMeasurementId
) {}
