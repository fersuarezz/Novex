package giis.ips.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Test
    void openTimeWithinTheSameDayJustAddsTheDuration() {
        assertEquals(wednesday(14, 0), clubHours.plusOpenTime(wednesday(10, 0), Duration.ofHours(4)));
    }

    @Test
    void openTimeEndingExactlyAtClosingStaysOnTheSameDay() {
        assertEquals(wednesday(22, 0), clubHours.plusOpenTime(wednesday(18, 0), Duration.ofHours(4)));
    }

    @Test
    void openTimeSkipsTheNightAndContinuesAtOpening() {
        assertEquals(LocalDateTime.of(2026, 10, 8, 9, 0), clubHours.plusOpenTime(wednesday(20, 0), Duration.ofHours(4)));
    }

    @Test
    void openTimeStartingBeforeOpeningCountsFromOpening() {
        assertEquals(wednesday(9, 0), clubHours.plusOpenTime(wednesday(3, 0), Duration.ofHours(2)));
    }

    @Test
    void openTimeStartingAfterClosingCountsFromTheNextOpening() {
        assertEquals(LocalDateTime.of(2026, 10, 8, 8, 0), clubHours.plusOpenTime(wednesday(23, 0), Duration.ofHours(1)));
    }

    @Test
    void openTimeSkipsSundays() {
        assertEquals(LocalDateTime.of(2026, 10, 12, 8, 0),
                clubHours.plusOpenTime(LocalDateTime.of(2026, 10, 10, 21, 0), Duration.ofHours(2)));
    }

    @Test
    void openTimeStartingOnSundayCountsFromMonday() {
        assertEquals(LocalDateTime.of(2026, 10, 12, 8, 0),
                clubHours.plusOpenTime(LocalDateTime.of(2026, 10, 11, 12, 0), Duration.ofHours(1)));
    }

    @Test
    void openTimeSpanningSeveralDays() {
        assertEquals(LocalDateTime.of(2026, 10, 9, 10, 0), clubHours.plusOpenTime(wednesday(10, 0), Duration.ofHours(30)));
    }

    @Test
    void openTimeCannotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> clubHours.plusOpenTime(wednesday(10, 0), Duration.ofHours(-1)));
    }
}
