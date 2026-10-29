package giis.ips.service.course;

import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.NewCourseDto;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CourseDao {

    long insert(NewCourseDto course);

    List<Course> findAll();

    /**
     * Cursos que se imparten en la instalación, del más antiguo al más reciente.
     */
    List<Course> findByFacility(long facilityId);

    Optional<Course> findById(long id);

    /**
     * Cursos que tienen sesión ese día, ordenados por hora de inicio.
     */
    List<Course> findOn(LocalDate day);

    /**
     * Los cursos con esos identificadores, del más antiguo al más reciente. Los que no existen no aparecen.
     */
    List<Course> findByIds(Collection<Long> ids);

    /**
     * Igual que {@link #findById(long)}, pero bloquea el curso hasta el fin de la transacción para que las
     * inscripciones y bajas del mismo curso se atiendan de una en una.
     */
    Optional<Course> findByIdForUpdate(long id);

    /**
     * Eventos de cualquier tipo que se imparten en la instalación y cuyas fechas se solapan con {@code [from, to]}.
     */
    List<Course> findByFacilityBetween(long facilityId, LocalDate from, LocalDate to);

    /**
     * Eventos de cualquier tipo que imparte el entrenador y cuyas fechas se solapan con {@code [from, to]}.
     */
    List<Course> findByInstructorBetween(long instructorId, LocalDate from, LocalDate to);
}
