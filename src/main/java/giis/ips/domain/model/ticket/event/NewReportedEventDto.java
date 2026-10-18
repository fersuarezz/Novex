package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;
import jakarta.annotation.Nullable;

public record NewReportedEventDto(
        long ticketId,
        long actorId,
        TicketStatus status,
        @Nullable String comment,
        @Nullable Long poolMeasurementId
) {}
