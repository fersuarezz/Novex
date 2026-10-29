package giis.ips.repository;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActiveDaysTest {

    @Test
    void convierteElMapaDeBitsDeDias() {
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), ActiveDays.toDays(124));
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), ActiveDays.toDays(84));
        assertEquals(EnumSet.of(DayOfWeek.SATURDAY), ActiveDays.toDays(2));
        assertEquals(EnumSet.of(DayOfWeek.SUNDAY), ActiveDays.toDays(1));
        assertTrue(ActiveDays.toDays(0).isEmpty());
    }

    @Test
    void convierteLosDiasAMapaDeBits() {
        assertEquals(124, ActiveDays.toMask(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)));
        assertEquals(84, ActiveDays.toMask(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)));
        assertEquals(1, ActiveDays.toMask(EnumSet.of(DayOfWeek.SUNDAY)));
        assertEquals(0, ActiveDays.toMask(EnumSet.noneOf(DayOfWeek.class)));
    }

    @Test
    void laConversionEsReversible() {
        for (int mask = 0; mask <= 127; mask++) {
            assertEquals(mask, ActiveDays.toMask(ActiveDays.toDays(mask)));
        }
    }
}
