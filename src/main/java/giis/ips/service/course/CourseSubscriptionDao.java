package giis.ips.service.course;

import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.EnrollmentCount;
import giis.ips.domain.model.course.SubscriptionStatus;

import java.util.Collection;
import java.util.List;
import java.util.Map;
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
     * Inscripciones con plaza y en lista de espera de cada curso. Los cursos sin inscripciones vigentes no
     * aparecen en el resultado.
     */
    Map<Long, EnrollmentCount> countByCourses(Collection<Long> courseIds);

    /**
     * Puesto del cliente en la lista de espera de cada curso en el que espera, por identificador de curso;
     * el 1 es el siguiente en entrar.
     */
    Map<Long, Integer> waitlistPositions(long clientId);

    boolean cancel(long subscriptionId);

    boolean activate(long subscriptionId);
}
