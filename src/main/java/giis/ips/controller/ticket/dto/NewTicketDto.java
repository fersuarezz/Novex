package giis.ips.controller.ticket.dto;

import giis.ips.domain.model.ticket.TicketType;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NewTicketDto(
        @NotNull TicketType type,
        @NotNull Long facilityId,
        @NotBlank String description,
        @Nullable Long poolMeasurementId
) {
}
