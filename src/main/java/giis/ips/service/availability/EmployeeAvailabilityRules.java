package giis.ips.service.availability;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.availability.EmployeeStatus;
import giis.ips.domain.model.workday.WorkdayDto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

final class EmployeeAvailabilityRules {

    private EmployeeAvailabilityRules() {}

    static EmployeeStatus statusAt(WorkdayDto workday, boolean isAbsent, ClubHours clubHours,
                                    LocalDateTime instant) {
        if (isAbsent) {
            return EmployeeStatus.ON_ABSENCE;
        }
        boolean isWorking = workday != null
                && clubHours.isOpenAt(instant)
                && isWorkingAt(workday, clubHours, instant);
        return isWorking ? EmployeeStatus.AVAILABLE : EmployeeStatus.NOT_WORKING;
    }

    private static boolean isWorkingAt(WorkdayDto workday, ClubHours clubHours, LocalDateTime instant) {
        LocalDate date = instant.toLocalDate();
        LocalTime time = instant.toLocalTime();
        LocalTime shiftEnd = workday.startHour().plusHours(workday.type().getDailyHours());
        return isContractValidOn(workday, date)
                && isActiveDay(workday, instant)
                && !time.isBefore(workday.startHour()) && time.isBefore(shiftEnd);
    }


    private static boolean isContractValidOn(WorkdayDto workday, LocalDate date) {
        return !date.isBefore(workday.contractStartDate())
                && (workday.contractEndDate() == null || !date.isAfter(workday.contractEndDate()));
    }


    private static boolean isActiveDay(WorkdayDto workday, LocalDateTime instant) {
        DayOfWeek day = instant.getDayOfWeek();   // lunes = bit 6 ... domingo = bit 0
        return workday.activeDays().contains(day);
    }
}
