package giis.ips.domain.model.ticket;

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

public record NewTicketDto(
        @NotNull TicketType type,
        @NotNull Long facilityId,
        @NotBlank String description,
        @Nullable Long poolMeasurementId
) {
}
