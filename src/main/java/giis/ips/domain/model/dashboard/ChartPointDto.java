package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;

public record ChartPointDto(
        String labelKey,
        BigDecimal value,
        @Nullable String href
) {
}
