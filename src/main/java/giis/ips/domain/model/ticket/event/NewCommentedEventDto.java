package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;

public record NewCommentedEventDto(
        long ticketId,
        long actorId,
        TicketStatus from,
        TicketStatus to,
        String comment
) {}
