package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;
import jakarta.annotation.Nullable;

public record NewAssignedEventDto(
        long ticketId,
        @Nullable Long actorId,  // null = sistema
        TicketStatus from,
        @Nullable Long previousAssigneeId,
        long newAssigneeId
) {}
