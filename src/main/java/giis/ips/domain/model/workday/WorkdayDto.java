package giis.ips.domain.model.workday;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record WorkdayDto(
        Long id,
        WorkdayType type,
        LocalDate contractStartDate,
        LocalDate contractEndDate,
        LocalTime startHour,
        Set<DayOfWeek> activeDays,
        Long userId
) {

    public WorkdayDto withUserId(long userId) {
        return new WorkdayDto(id, type, contractStartDate, contractEndDate, startHour, activeDays, userId);
    }

    public WorkdayDto withId(long id) {
        return new WorkdayDto(id, type, contractStartDate, contractEndDate, startHour, activeDays, userId);
    }

    public boolean overlaps(LocalDate from, LocalDate to) {
        return !contractStartDate.isAfter(to) && !contractEndDate.isBefore(from);
    }

    public boolean isActiveOn(LocalDate date) {
        return overlaps(date, date);
    }

    public LocalTime endHour() {
        return startHour.plusHours(type.getDailyHours());
    }

    /**
     * Indica si el empleado trabaja el día indicado: contrato vigente y día de la semana activo.
     */
    public boolean worksOn(LocalDate date) {
        return isActiveOn(date) && activeDays.contains(date.getDayOfWeek());
    }

    /**
     * Indica si el turno contiene por completo el tramo horario {@code [from, to]}.
     */
    public boolean covers(LocalTime from, LocalTime to) {
        return !from.isBefore(startHour) && !to.isAfter(endHour());
    }
}