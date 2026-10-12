package giis.ips.service.availability;

import giis.ips.config.ClubSchedule;
import giis.ips.domain.model.availability.EmployeeStatus;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmployeeAvailabilityRulesTest {

    private final ClubSchedule clubSchedule = new ClubSchedule(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4);


    private final WorkdayDto mondayToFridayWorkday = new WorkdayDto(1L, WorkdayType.FULL_TIME,
            LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),null);

    private static LocalDateTime monday(int hour, int minute) {
        return LocalDateTime.of(2026, 10, 5, hour, minute);
    }

    @Test
    void availableDuringShift() {
        assertEquals(EmployeeStatus.AVAILABLE,
                EmployeeAvailabilityRules.statusAt(mondayToFridayWorkday, false, clubSchedule, monday(10, 0)));
    }

    @Test
    void shiftStartIsInclusiveAndEndIsExclusive() {
        assertEquals(EmployeeStatus.AVAILABLE,
                EmployeeAvailabilityRules.statusAt(mondayToFridayWorkday, false, clubSchedule, monday(8, 0)));
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(mondayToFridayWorkday, false, clubSchedule, monday(16, 0)));
    }

    @Test
    void notWorkingOutsideShift() {
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(mondayToFridayWorkday, false, clubSchedule, monday(7, 30)));
    }

    @Test
    void absenceWinsOverShift() {
        assertEquals(EmployeeStatus.ON_ABSENCE,
                EmployeeAvailabilityRules.statusAt(mondayToFridayWorkday, true, clubSchedule, monday(10, 0)));
    }

    @Test
    void notWorkingWithoutWorkday() {
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(null, false, clubSchedule, monday(10, 0)));
    }

    @Test
    void notWorkingOnInactiveDay() {
        LocalDateTime saturday = LocalDateTime.of(2026, 10, 10, 10, 0);   // el bitmap 124 no incluye sábado
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(mondayToFridayWorkday, false, clubSchedule, saturday));
    }

    @Test
    void notWorkingOnSundayEvenIfDayIsActive() {
        WorkdayDto allWeek = new WorkdayDto(1L, WorkdayType.FULL_TIME,
                LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.SUNDAY),null);
        LocalDateTime sunday = LocalDateTime.of(2026, 10, 4, 10, 0);       // el club está cerrado
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(allWeek, false, clubSchedule, sunday));
    }

    @Test
    void notWorkingWhenContractEnded() {
        WorkdayDto ended = new WorkdayDto(1L, WorkdayType.FULL_TIME,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),null);
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(ended, false, clubSchedule, monday(10, 0)));
    }

    @Test
    void partTimeEndsAfterFourHours() {
        WorkdayDto partTime = new WorkdayDto(1L, WorkdayType.PART_TIME,
                LocalDate.of(2026, 1, 1), null, LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.THURSDAY),null);
        assertEquals(EmployeeStatus.NOT_WORKING,
                EmployeeAvailabilityRules.statusAt(partTime, false, clubSchedule, monday(12, 0)));
    }
}