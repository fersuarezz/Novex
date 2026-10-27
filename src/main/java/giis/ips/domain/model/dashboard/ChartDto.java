package giis.ips.domain.model.dashboard;

import java.util.List;

public record ChartDto(
        ChartType type,
        List<ChartPointDto> points
) {
}
