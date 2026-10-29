package giis.ips.domain.model.event;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * Evento de una instalación. Se imparte entre {@code startDate} y {@code endDate}, los días de la semana
 * de {@code activeDays}, de {@code startTime} a {@code endTime}.
 */
public record EventDto(long id,
                       String name,
                       EventType type,
                       LocalDate startDate,
                       LocalDate endDate,
                       Set<DayOfWeek> activeDays,
                       LocalTime startTime,
                       LocalTime endTime,
                       long facilityId) {

}
