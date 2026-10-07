package giis.ips.repository.workday;

import java.time.LocalDate;
import java.time.LocalTime;

record WorkdayEntity(
        Long id,
        String type,
        LocalDate contractStartDate,
        LocalDate contractEndDate,
        LocalTime startHour,
        //TODO: Revisar si son nullable
        Integer activeDays,
        long userId
) {
}
