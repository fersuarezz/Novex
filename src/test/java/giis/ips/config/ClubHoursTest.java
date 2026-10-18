package giis.ips.config;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClubHoursTest {

    private final ClubHours clubHours = new ClubHours(LocalTime.of(7, 0), LocalTime.of(22, 0));

    private static LocalDateTime wednesday(int hour, int minute) {
        return LocalDateTime.of(2026, 10, 7, hour, minute);
    }

    @Test
    void openingTimeIsInclusive() {
        assertFalse(clubHours.isOpenAt(wednesday(6, 59)));
        assertTrue(clubHours.isOpenAt(wednesday(7, 0)));
    }

    @Test
    void closingTimeIsExclusive() {
        assertTrue(clubHours.isOpenAt(wednesday(21, 59)));
        assertFalse(clubHours.isOpenAt(wednesday(22, 0)));
    }

    @Test
    void openOnSaturday() {
        assertTrue(clubHours.isOpenAt(LocalDateTime.of(2026, 10, 10, 11, 0)));
    }

    @Test
    void closedOnSunday() {
        assertFalse(clubHours.isOpenAt(LocalDateTime.of(2026, 10, 11, 11, 0)));
    }
}
