package giis.ips.domain.model.team;

import java.time.DayOfWeek;
import java.util.List;

public record DayCoverageDto(
        DayOfWeek day,
        List<TimeRangeDto> gaps
) {
    public boolean covered() {
        return gaps.isEmpty();
    }
}
