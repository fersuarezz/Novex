package giis.ips.domain.model.course;

import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * Curso con los nombres de su instalación y su entrenador y con su ocupación, tal como se muestra.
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

    public static CourseDto of(Course course, String facilityName, @Nullable String instructorName,
                               EnrollmentCount enrollment) {
        return new CourseDto(course.id(), course.name(), course.schedule(), course.capacity(), course.facilityId(),
                facilityName, course.instructorId(), instructorName, enrollment.enrolled(), enrollment.waiting());
    }

    public boolean hasFreeSeat() {
        return enrolled < capacity;
    }

    public boolean hasEnded(LocalDate today) {
        return schedule.endDate().isBefore(today);
    }
}
