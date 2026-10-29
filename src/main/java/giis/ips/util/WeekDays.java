package giis.ips.util;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

/**
 * Mapa de bits de días de la semana, como se guarda en las columnas {@code activeDays}
 * (workday, event, invoice): lunes = 64, martes = 32 ... sábado = 2, domingo = 1.
 */
public final class WeekDays {

    private WeekDays() {
    }

    /** Bit de un día en el mapa: lunes = 64 ... domingo = 1. */
    public static int bitOf(DayOfWeek day) {
        return 1 << (DayOfWeek.SUNDAY.getValue() - day.getValue());
    }

    public static int toMask(Set<DayOfWeek> days) {
        int mask = 0;
        for (DayOfWeek day : days) {
            mask |= bitOf(day);
        }
        return mask;
    }

    public static Set<DayOfWeek> toDays(int mask) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if ((mask & bitOf(day)) != 0) {
                days.add(day);
            }
        }
        return days;
    }
}
