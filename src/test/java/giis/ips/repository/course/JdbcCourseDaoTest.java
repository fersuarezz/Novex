package giis.ips.repository.course;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.service.course.CourseDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcCourseDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/courses-test-data.sql"})
class JdbcCourseDaoTest {

    private static final Set<DayOfWeek> LUNES_Y_JUEVES = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY);

    @Autowired
    private CourseDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void findAllDevuelveSoloCursosOrdenadosPorFechaDeInicio() {
        assertEquals(List.of(1L, 2L), ids(dao.findAll()));
    }

    @Test
    void findByFacilityDevuelveSoloLosCursosDeLaInstalacion() {
        assertEquals(List.of(1L), ids(dao.findByFacility(1)));
        // El torneo de la instalación 2 es una competición, no un curso
        assertEquals(List.of(2L), ids(dao.findByFacility(2)));
    }

    @Test
    void findByFacilityDeUnaInstalacionSinCursosDevuelveVacio() {
        assertTrue(dao.findByFacility(99).isEmpty());
    }

    @Test
    void findByIdConvierteElCursoADto() {
        CourseDto curso = dao.findById(1).orElseThrow();

        assertEquals("Natacion iniciacion", curso.name());
        assertEquals(LocalDate.of(2026, 11, 2), curso.schedule().startDate());
        assertEquals(LocalDate.of(2026, 12, 18), curso.schedule().endDate());
        assertEquals(LocalTime.of(17, 0), curso.schedule().startTime());
        assertEquals(60, curso.schedule().durationMin());
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), curso.schedule().days());
        assertEquals(2, curso.capacity());
        assertEquals(1L, curso.facilityId());
        assertEquals("Piscina Cubierta", curso.facilityName());
        assertEquals(2L, curso.instructorId());
        assertEquals("Ana Perez Gil", curso.instructorName());
    }

    @Test
    void findByIdCuentaLasPlazasOcupadasYLaListaDeEspera() {
        CourseDto curso = dao.findById(1).orElseThrow();

        assertEquals(2, curso.enrolled());
        assertEquals(2, curso.waiting());
    }

    @Test
    void lasBajasNoCuentanComoPlazaNiComoEspera() {
        CourseDto padel = dao.findById(2).orElseThrow();

        assertEquals(1, padel.enrolled());
        assertEquals(0, padel.waiting());
    }

    @Test
    void findByIdNoDevuelveEventosQueNoSonCursos() {
        assertTrue(dao.findById(3).isEmpty());
    }

    @Test
    void findByIdDeUnCursoInexistenteDevuelveVacio() {
        assertTrue(dao.findById(99).isEmpty());
    }

    @Test
    void findByIdForUpdateDevuelveElCurso() {
        assertEquals(1L, dao.findByIdForUpdate(1).orElseThrow().id());
    }

    @Test
    void findByIdForUpdateDeUnCursoInexistenteDevuelveVacio() {
        assertTrue(dao.findByIdForUpdate(99).isEmpty());
    }

    @Test
    void findByFacilityBetweenIncluyeEventosDeCualquierTipo() {
        assertEquals(List.of(2L, 3L), ids(dao.findByFacilityBetween(2, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))));
    }

    @Test
    void findByFacilityBetweenIncluyeLosExtremosDelRango() {
        assertEquals(List.of(2L, 3L), ids(dao.findByFacilityBetween(2, LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 7))));
        assertEquals(List.of(1L), ids(dao.findByFacilityBetween(1, LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 31))));
        assertEquals(List.of(1L), ids(dao.findByFacilityBetween(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 2))));
    }

    @Test
    void findByFacilityBetweenNoIncluyeEventosFueraDelRango() {
        assertTrue(dao.findByFacilityBetween(1, LocalDate.of(2026, 12, 19), LocalDate.of(2027, 1, 31)).isEmpty());
        assertTrue(dao.findByFacilityBetween(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 1)).isEmpty());
    }

    @Test
    void findByFacilityBetweenDevuelveElEventoSinEntrenador() {
        CourseDto torneo = dao.findByFacilityBetween(2, LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 7)).stream()
                .filter(c -> c.id() == 3).findFirst().orElseThrow();

        assertNull(torneo.instructorId());
        assertNull(torneo.instructorName());
    }

    @Test
    void findByInstructorBetweenSoloDevuelveLosEventosDelEntrenador() {
        assertEquals(List.of(1L), ids(dao.findByInstructorBetween(2, LocalDate.of(2026, 11, 1), LocalDate.of(2027, 12, 31))));
        assertEquals(List.of(2L), ids(dao.findByInstructorBetween(3, LocalDate.of(2026, 11, 1), LocalDate.of(2027, 12, 31))));
    }

    @Test
    void findByInstructorBetweenNoIncluyeEventosFueraDelRango() {
        assertTrue(dao.findByInstructorBetween(2, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)).isEmpty());
    }

    @Test
    void insertGuardaElCursoComoTipoCursoYPuedeLeerse() {
        long id = dao.insert(new NewCourseDto("Yoga", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 3, 31),
                LocalTime.of(10, 30), 45, LUNES_Y_JUEVES, 12, 2L, 3L));

        CourseDto curso = dao.findById(id).orElseThrow();
        assertEquals("Yoga", curso.name());
        assertEquals(LocalTime.of(10, 30), curso.schedule().startTime());
        assertEquals(45, curso.schedule().durationMin());
        assertEquals(LUNES_Y_JUEVES, curso.schedule().days());
        assertEquals(12, curso.capacity());
        assertEquals(2L, curso.facilityId());
        assertEquals(3L, curso.instructorId());
        assertEquals(0, curso.enrolled());
        assertEquals("COURSE", jdbc.queryForObject("SELECT type FROM `event` WHERE id = ?", String.class, id));
        assertEquals(72, jdbc.queryForObject("SELECT active_days FROM `event` WHERE id = ?", Integer.class, id));
    }

    @Test
    void insertRechazaUnaInstalacionInexistente() {
        NewCourseDto curso = new NewCourseDto("Yoga", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 3, 31),
                LocalTime.of(10, 30), 45, LUNES_Y_JUEVES, 12, 99L, 3L);

        assertThrows(DataIntegrityViolationException.class, () -> dao.insert(curso));
    }

    private static List<Long> ids(List<CourseDto> cursos) {
        return cursos.stream().map(CourseDto::id).toList();
    }
}
