package giis.ips.controller.course;

import giis.ips.domain.model.course.NewCourseDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * Datos del formulario de alta de curso. Los campos son nulos mientras no se rellenan, y por eso no se usa
 * {@link NewCourseDto} directamente: el formulario tiene que poder volver a mostrarse a medias.
 */
public record CourseForm(
        String name,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
        @NotNull Integer durationMin,
        Set<DayOfWeek> days,
        @NotNull Integer capacity,
        @NotNull Long facilityId,
        @NotNull Long instructorId
) {

    public CourseForm {
        days = days == null ? Set.of() : days;
    }

    public static CourseForm empty() {
        return new CourseForm(null, null, null, null, null, Set.of(), null, null, null);
    }

    /**
     * Formulario vacío salvo por la instalación elegida.
     */
    public static CourseForm forFacility(long facilityId) {
        return new CourseForm(null, null, null, null, null, Set.of(), null, facilityId, null);
    }

    public NewCourseDto toNewCourse() {
        return new NewCourseDto(name, startDate, endDate, startTime, durationMin, days, capacity, facilityId, instructorId);
    }
}
