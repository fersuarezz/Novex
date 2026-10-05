package giis.ips.domain.model.workday;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record WorkdayDto(
        Long id,
        WorkdayType type,
        LocalDate contractStartDate,
        LocalDate contractEndDate,
        LocalTime startHour,
        Set<DayOfWeek> activeDays,
        Long userId
) {
}
