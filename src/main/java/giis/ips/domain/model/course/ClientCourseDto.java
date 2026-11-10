package giis.ips.domain.model.course;

import jakarta.annotation.Nullable;

/**
 * Curso en el que un cliente está inscrito o en lista de espera.
 *
 * @param waitlistPosition puesto en la lista de espera (el 1 es el siguiente en entrar), {@code null} si tiene plaza
 */
public record ClientCourseDto(
        CourseDto course,
        SubscriptionStatus status,
        @Nullable Integer waitlistPosition
) {}
