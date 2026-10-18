package giis.ips.service.workday;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.workday.WorkdayDto;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Component
public class WorkdayValidator {

    private final static List<Set<DayOfWeek>> VALID_DAYS = List.of(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
            EnumSet.range(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)
    );

    private final ClubHours clubHours;

    public WorkdayValidator(ClubHours clubHours) {
        this.clubHours = clubHours;
    }

    public void validate(WorkdayDto workdayDto) throws ValidationException {
        if (!VALID_DAYS.contains(workdayDto.activeDays()))
            throw new ValidationException("workday.invalidActiveDaysPeriod");

        if (workdayDto.startHour().getMinute() != 0 || workdayDto.startHour().getSecond() != 0)
            throw new ValidationException("workday.invalidStartTimeMinutes");

        if (workdayDto.startHour().isBefore(clubHours.opening()))
            throw new ValidationException("workday.invalidStartTime");

        LocalTime end = workdayDto.startHour().plusHours(workdayDto.type().getDailyHours());
        if (end.isBefore(workdayDto.startHour()) || end.isAfter(clubHours.closing()))
            throw new ValidationException("workday.invalidEndTime");

        if (workdayDto.contractEndDate().isBefore(workdayDto.contractStartDate()))
            throw new ValidationException("workday.invalidContractEndDate");
    }
}
