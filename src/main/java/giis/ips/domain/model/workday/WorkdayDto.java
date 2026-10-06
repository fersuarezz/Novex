package giis.ips.domain.model.workday;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record WorkdayDto(
        long id,
        long userId,
        WorkdayType type,
        LocalDate contractStartDate,
        LocalDate contractEndDate,
        LocalTime startHour,
        Set<DayOfWeek> activeDays
) {
}
