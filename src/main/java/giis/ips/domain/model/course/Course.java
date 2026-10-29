package giis.ips.domain.model.course;

import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * Datos propios del curso, sin los de otras tablas ni su ocupación. Cuando se piden los eventos que coinciden con
 * unas fechas pueden ser de cualquier tipo, no solo cursos.
 */
public record Course(
        long id,
        String name,
        CourseSchedule schedule,
        int capacity,
        long facilityId,
        @Nullable Long instructorId
) {

    public boolean hasEnded(LocalDate today) {
        return schedule.endDate().isBefore(today);
    }
}
