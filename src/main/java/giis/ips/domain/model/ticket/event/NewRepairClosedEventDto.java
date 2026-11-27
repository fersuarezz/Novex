package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;

import java.time.LocalDateTime;

public record NewRepairClosedEventDto(
        long ticketId,
        long actorId,
        TicketStatus status,
        LocalDateTime startsAt,
        LocalDateTime closedAt
) {}
