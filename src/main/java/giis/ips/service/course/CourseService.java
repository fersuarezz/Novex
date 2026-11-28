package giis.ips.service.course;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CreatedCourse;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface CourseService {

    /**
     * Crea un curso si sus datos son válidos y la instalación y el entrenador están libres durante todas sus sesiones.
     * Las reservas de la instalación que coinciden con sus sesiones se cancelan: el curso tiene prioridad.
     *
     * @return identificador del curso creado y reservas que se han cancelado
     */
    CreatedCourse createCourse(NewCourseDto course) throws ApplicationException;

    /**
     * Plazas máximas que podría tener un curso con ese horario en la instalación, teniendo en cuenta los cursos
     * que ya coinciden con él.
     */
    SeatAvailability availableSeats(long facilityId, CourseSchedule schedule) throws ApplicationException;

    List<CourseDto> listCourses();

    /**
     * Cursos que se imparten en la instalación, del más antiguo al más reciente.
     */
    List<CourseDto> listCoursesByFacility(long facilityId);

    /**
     * Cursos que todavía no han terminado y en los que el cliente no está inscrito ni en lista de espera.
     */
    List<CourseDto> listAvailableFor(long clientId);

    List<EmployeeDto> listInstructors();

    /**
     * Inscribe a un cliente en un curso: con plaza si queda alguna libre y, si no, en la lista de espera.
     *
     * @return {@link SubscriptionStatus#ACTIVE} o {@link SubscriptionStatus#WAITLIST}
     */
    SubscriptionStatus enroll(long courseId, long clientId) throws ApplicationException;

    /**
     * Da de baja a un cliente de un curso o de su lista de espera. Si deja una plaza libre, entra el primero
     * de la lista de espera.
     */
    void unsubscribe(long courseId, long clientId) throws ApplicationException;

    /**
     * Cursos en los que el cliente tiene plaza o espera una.
     */
    List<ClientCourseDto> listMine(long clientId);

    /**
     * Sesiones de los cursos de la instalación que coinciden en algún momento con {@code [from, to)}, y que por
     * tanto se cancelan si una orden de reparación bloquea ese periodo. No cancela nada: una sesión está cancelada
     * mientras coincida con una orden que bloquea la instalación.
     */
    int countSessionsAffectedByRepair(long facilityId, LocalDateTime from, LocalDateTime to);

    /**
     * Fechas con sesión cancelada por una orden de reparación de cada curso de la instalación dentro de
     * {@code [from, to]}, por identificador de curso.
     */
    Map<Long, Set<LocalDate>> listCancelledSessions(long facilityId, LocalDate from, LocalDate to);

    Map<Long, Set<LocalDate>> listCancelledSessions(Collection<Course> courses, LocalDate from, LocalDate to);

    int countSessionsAffectedByExtension(long facilityId, LocalDateTime oldEnd, LocalDateTime newEnd);
}
