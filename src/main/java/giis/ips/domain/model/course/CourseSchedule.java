package giis.ips.domain.model.course;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Cuándo se imparte un curso: entre dos fechas, los días de la semana indicados, a la misma hora y con la
 * misma duración todos los días.
 */
public record CourseSchedule(
        LocalDate startDate,
        LocalDate endDate,
        LocalTime startTime,
        int durationMin,
        Set<DayOfWeek> days
) {

    public LocalTime endTime() {
        return startTime.plusMinutes(durationMin);
    }

    /**
     * Fechas en las que hay sesión.
     */
    public Stream<LocalDate> sessionDates() {
        return startDate.datesUntil(endDate.plusDays(1))
                .filter(date -> days.contains(date.getDayOfWeek()));
    }

    /**
     * Indica si ambos horarios coinciden en algún momento: hay una fecha con sesión en los dos y las franjas
     * horarias de ese día se solapan.
     */
    public boolean overlaps(CourseSchedule other) {
        boolean timesOverlap = startTime.isBefore(other.endTime()) && other.startTime.isBefore(endTime());
        if (!timesOverlap) return false;

        LocalDate from = startDate.isAfter(other.startDate) ? startDate : other.startDate;
        LocalDate to = endDate.isBefore(other.endDate) ? endDate : other.endDate;
        return !from.isAfter(to) && from.datesUntil(to.plusDays(1))
                .anyMatch(date -> days.contains(date.getDayOfWeek()) && other.days.contains(date.getDayOfWeek()));
    }
}
