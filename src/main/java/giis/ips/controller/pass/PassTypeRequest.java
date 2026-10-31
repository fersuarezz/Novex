package giis.ips.controller.pass;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PassTypeRequest(@NotNull Integer uses, @NotNull BigDecimal basePrice) {
}
