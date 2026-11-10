package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;

public record NewUnassignedEventDto(
        long ticketId,
        long actorId,
        TicketStatus from,
        long previousAssigneeId
) {}
