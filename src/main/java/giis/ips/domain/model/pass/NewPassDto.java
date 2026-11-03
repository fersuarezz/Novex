package giis.ips.domain.model.pass;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record NewPassDto(
        @NotBlank String facilityType,
        @NotNull @Positive Integer uses
) {
}
