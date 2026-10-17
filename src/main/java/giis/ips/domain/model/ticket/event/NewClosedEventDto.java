package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;

public record NewClosedEventDto (
    long ticketId,
    long actorId,
    TicketStatus from
){}
