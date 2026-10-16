package giis.ips.domain.model.ticket.event;

import jakarta.annotation.Nullable;

public record NewCreatedEventDto(
        long ticketId,
        long actorId,
        @Nullable String comment,
        @Nullable Long poolMeasurementId
) {}
