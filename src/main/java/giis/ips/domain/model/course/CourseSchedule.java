package giis.ips.domain.model.course;

import giis.ips.domain.model.repair.RepairOrderDto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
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
     * Fechas de las sesiones que coinciden en algún momento con {@code [from, to)}.
     */
    public Stream<LocalDate> sessionDatesBetween(LocalDateTime from, LocalDateTime to) {
        return sessionDates().filter(date -> {
            LocalDateTime sessionStart = date.atTime(startTime);
            return sessionStart.isBefore(to) && sessionStart.plusMinutes(durationMin).isAfter(from);
        });
    }

    /**
     * Fechas de las sesiones canceladas porque coinciden con alguna de las órdenes de reparación, mientras
     * bloquean la instalación.
     */
    public Set<LocalDate> cancelledBy(Collection<RepairOrderDto> orders) {
        return orders.stream()
                .flatMap(order -> sessionDatesBetween(order.startsAt(), order.endsAt()))
                .collect(Collectors.toSet());
    }

    /**
     * Indica si hay sesión ese día.
     */
    public boolean occursOn(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate) && days.contains(date.getDayOfWeek());
    }

    /**
     * Indica si una sesión está en marcha a esa hora (el fin no cuenta).
     */
    public boolean isRunningAt(LocalTime time) {
        return !time.isBefore(startTime) && time.isBefore(endTime());
    }

    /**
     * Indica si ambos horarios coinciden en algún momento: hay una fecha con sesión en los dos y las franjas
     * horarias de ese día se solapan.
     */
    public boolean overlaps(CourseSchedule other) {
        return overlaps(other, Set.of());
    }

    /**
     * Igual que {@link #overlaps(CourseSchedule)}, sin contar las fechas en que el otro horario tiene la sesión
     * cancelada.
     */
    public boolean overlaps(CourseSchedule other, Set<LocalDate> otherCancelled) {
        boolean timesOverlap = startTime.isBefore(other.endTime()) && other.startTime.isBefore(endTime());
        if (!timesOverlap) return false;

        LocalDate from = startDate.isAfter(other.startDate) ? startDate : other.startDate;
        LocalDate to = endDate.isBefore(other.endDate) ? endDate : other.endDate;
        return !from.isAfter(to) && from.datesUntil(to.plusDays(1))
                .anyMatch(date -> days.contains(date.getDayOfWeek()) && other.days.contains(date.getDayOfWeek())
                        && !otherCancelled.contains(date));
    }
}
