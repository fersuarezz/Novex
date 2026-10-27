package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;

public record KpiMetricDto(
        String labelKey,
        @Nullable BigDecimal value,
        KpiUnit unit
) {
}
