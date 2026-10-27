package giis.ips.service.course;

import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.SubscriptionStatus;

import java.util.List;
import java.util.Optional;

public interface CourseSubscriptionDao {

    long insert(long courseId, long clientId, SubscriptionStatus status);

    /**
     * Inscripción vigente (con plaza o en lista de espera) del cliente en el curso.
     */
    Optional<CourseSubscriptionDto> findCurrent(long courseId, long clientId);

    List<CourseSubscriptionDto> findCurrentByClient(long clientId);

    /**
     * Primera inscripción en lista de espera del curso, según el orden de llegada.
     */
    Optional<CourseSubscriptionDto> findFirstWaiting(long courseId);

    /**
     * Puesto en la lista de espera de una inscripción; el 1 es el siguiente en entrar.
     */
    int waitlistPosition(CourseSubscriptionDto subscription);

    boolean cancel(long subscriptionId);

    boolean activate(long subscriptionId);
}
