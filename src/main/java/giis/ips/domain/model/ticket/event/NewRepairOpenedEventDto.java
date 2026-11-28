package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;

import java.time.LocalDateTime;

public record NewRepairOpenedEventDto(
        long ticketId,
        long actorId,
        TicketStatus status,
        String actions,
        LocalDateTime startsAt,
        LocalDateTime expectedEndAt,
        int estimatedHours
) {}
