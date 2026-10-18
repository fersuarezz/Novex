package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;
import jakarta.annotation.Nullable;

public record NewInfoAnsweredEventDto (
    long ticketId,
    @Nullable Long actorId,  // null = sistema
    TicketStatus from
){}
