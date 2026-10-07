package giis.ips.domain.model.team;

import java.time.LocalTime;

public record TimeRangeDto(
        LocalTime start,
        LocalTime end
) {
}
