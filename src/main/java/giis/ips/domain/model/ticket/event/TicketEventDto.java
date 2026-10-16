package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

public record TicketEventDto(
        long id,
        TicketEventType type,
        @Nullable TicketStatus from,
        @Nullable TicketStatus to,
        @Nullable String comment,
        LocalDateTime createdAt,
        long ticketId,
        @Nullable Long actorId,
        @Nullable Long previousAssigneeId,
        @Nullable Long newAssigneeId,
        @Nullable Long poolMeasurementId
) {}
