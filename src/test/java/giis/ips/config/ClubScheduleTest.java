package giis.ips.config;

import giis.ips.domain.model.workday.WorkdayType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClubScheduleTest {

    private final ClubSchedule clubSchedule = new ClubSchedule(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4);

    private static LocalDateTime wednesday(int hour, int minute) {
        return LocalDateTime.of(2026, 10, 7, hour, minute);
    }

    @Test
    void openingTimeIsInclusive() {
        assertFalse(clubSchedule.isOpenAt(wednesday(6, 59)));
        assertTrue(clubSchedule.isOpenAt(wednesday(7, 0)));
    }

    @Test
    void closingTimeIsExclusive() {
        assertTrue(clubSchedule.isOpenAt(wednesday(21, 59)));
        assertFalse(clubSchedule.isOpenAt(wednesday(22, 0)));
    }

    @Test
    void openOnSaturday() {
        assertTrue(clubSchedule.isOpenAt(LocalDateTime.of(2026, 10, 10, 11, 0)));
    }

    @Test
    void closedOnSunday() {
        assertFalse(clubSchedule.isOpenAt(LocalDateTime.of(2026, 10, 11, 11, 0)));
    }

    @Test
    void shiftDurationDependsOnWorkdayType() {
        assertEquals(Duration.ofHours(8), clubSchedule.shiftDuration(WorkdayType.FULL_TIME));
        assertEquals(Duration.ofHours(4), clubSchedule.shiftDuration(WorkdayType.PART_TIME));
    }

    @Test
    void readsTheScheduleFromTextProperties() {
        ClubSchedule fromProperties = new ClubSchedule("09:00", "20:00", 8, 4);

        assertFalse(fromProperties.isOpenAt(wednesday(8, 0)));
        assertTrue(fromProperties.isOpenAt(wednesday(19, 59)));
        assertFalse(fromProperties.isOpenAt(wednesday(20, 0)));
    }
}
