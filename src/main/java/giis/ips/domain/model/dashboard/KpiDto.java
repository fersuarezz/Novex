package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

import java.util.List;

public record KpiDto(
        KpiKey key,
        List<KpiMetricDto> metrics,
        @Nullable ChartDto chart,
        @Nullable String detailPath
) {
}
