package giis.ips.domain.model.course;

import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * Curso junto con su ocupación.
 *
 * @param enrolled inscripciones activas, las que ocupan plaza
 * @param waiting  inscripciones en lista de espera
 */
public record CourseDto(
        long id,
        String name,
        CourseSchedule schedule,
        int capacity,
        long facilityId,
        String facilityName,
        @Nullable Long instructorId,
        @Nullable String instructorName,
        int enrolled,
        int waiting
) {

    public boolean hasFreeSeat() {
        return enrolled < capacity;
    }

    public boolean hasEnded(LocalDate today) {
        return schedule.endDate().isBefore(today);
    }
}
