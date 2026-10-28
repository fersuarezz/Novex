package giis.ips.service.course;

import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.NewCourseDto;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CourseDao {

    long insert(NewCourseDto course);

    List<CourseDto> findAll();

    /**
     * Cursos que se imparten en la instalación, del más antiguo al más reciente.
     */
    List<CourseDto> findByFacility(long facilityId);

    Optional<CourseDto> findById(long id);

    /**
     * Igual que {@link #findById(long)}, pero bloquea el curso hasta el fin de la transacción para que las
     * inscripciones y bajas del mismo curso se atiendan de una en una.
     */
    Optional<CourseDto> findByIdForUpdate(long id);

    /**
     * Eventos de cualquier tipo que se imparten en la instalación y cuyas fechas se solapan con {@code [from, to]}.
     */
    List<CourseDto> findByFacilityBetween(long facilityId, LocalDate from, LocalDate to);

    /**
     * Eventos de cualquier tipo que imparte el entrenador y cuyas fechas se solapan con {@code [from, to]}.
     */
    List<CourseDto> findByInstructorBetween(long instructorId, LocalDate from, LocalDate to);
}
