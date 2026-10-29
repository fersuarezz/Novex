package giis.ips.repository;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

/**
 * Conversión entre un conjunto de días de la semana y el mapa de bits que guarda la base de datos
 * (columnas {@code activeDays} y {@code active_days}).
 */
public final class ActiveDays {

    private ActiveDays() {}

    public static int toMask(Set<DayOfWeek> days) {
        int mask = 0;
        for (DayOfWeek day : days) {
            mask |= bitOf(day);
        }
        return mask;
    }

    /**
     * Convierte el mapa de bits de dias activos: lunes = 64, martes = 32 ... sabado = 2, domingo = 1.
     */
    public static Set<DayOfWeek> toDays(int mask) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if ((mask & bitOf(day)) != 0) {
                days.add(day);
            }
        }
        return days;
    }

    private static int bitOf(DayOfWeek day) {
        return 1 << (DayOfWeek.SUNDAY.getValue() - day.getValue());
    }
}
