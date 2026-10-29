package giis.ips.util;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeekDaysTest {

    @Test
    void bitOfVaDeLunes64ADomingo1() {
        assertEquals(64, WeekDays.bitOf(DayOfWeek.MONDAY));
        assertEquals(32, WeekDays.bitOf(DayOfWeek.TUESDAY));
        assertEquals(2, WeekDays.bitOf(DayOfWeek.SATURDAY));
        assertEquals(1, WeekDays.bitOf(DayOfWeek.SUNDAY));
    }

    @Test
    void toDaysConvierteElMapaEnDias() {
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), WeekDays.toDays(124));
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), WeekDays.toDays(84));
        assertEquals(EnumSet.of(DayOfWeek.SATURDAY), WeekDays.toDays(2));
        assertEquals(EnumSet.of(DayOfWeek.SUNDAY), WeekDays.toDays(1));
        assertTrue(WeekDays.toDays(0).isEmpty());
    }

    @Test
    void toMaskEsLaInversaDeToDays() {
        assertEquals(126, WeekDays.toMask(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)));
        assertEquals(84, WeekDays.toMask(Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)));
        assertEquals(0, WeekDays.toMask(Set.of()));
        for (int mask = 0; mask <= 127; mask++) {
            assertEquals(mask, WeekDays.toMask(WeekDays.toDays(mask)));
        }
    }
}
