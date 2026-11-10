package giis.ips.service.course;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CreatedCourse;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;

import java.util.List;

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
}
