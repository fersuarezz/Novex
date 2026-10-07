package giis.ips.domain.model.team;

import java.util.List;

public record CoverageDto(
        List<DayCoverageDto> days
) {
    public boolean fullyCovered() {
        return days.stream().allMatch(DayCoverageDto::covered);
    }
}
