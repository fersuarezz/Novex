package giis.ips.repository.course;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.course.Course;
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
    void findAllDevuelveLosCursosOrdenadosPorFechaDeInicio() {
        assertEquals(List.of(1L, 2L, 3L), ids(dao.findAll()));
    }

    @Test
    void findByFacilityDeUnaInstalacionSinCursosDevuelveVacio() {
        assertTrue(dao.findByFacility(99).isEmpty());
    }

    @Test
    void findByIdsDevuelveSoloLosCursosPedidosOrdenadosPorFechaDeInicio() {
        assertEquals(List.of(1L, 2L), ids(dao.findByIds(List.of(2L, 1L))));
        assertEquals(List.of(2L), ids(dao.findByIds(List.of(2L, 99L))));
    }

    @Test
    void findByIdsSinIdentificadoresDevuelveVacio() {
        assertTrue(dao.findByIds(List.of()).isEmpty());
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
    void findByFacilityBetweenDevuelveElCursoSinEntrenador() {
        Course sinEntrenador = dao.findByFacilityBetween(2, LocalDate.of(2026, 11, 7), LocalDate.of(2026, 11, 7)).stream()
                .filter(c -> c.id() == 3).findFirst().orElseThrow();

        assertNull(sinEntrenador.instructorId());
    }

    @Test
    void findByInstructorBetweenNoIncluyeEventosFueraDelRango() {
        assertTrue(dao.findByInstructorBetween(2, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)).isEmpty());
    }

    @Test
    void insertGuardaElCursoComoTipoCursoYPuedeLeerse() {
        long id = dao.insert(new NewCourseDto("Yoga", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 3, 31),
                LocalTime.of(10, 30), 45, LUNES_Y_JUEVES, 12, 2L, 3L));

        Course curso = dao.findById(id).orElseThrow();
        assertEquals("Yoga", curso.name());
        assertEquals(LocalTime.of(10, 30), curso.schedule().startTime());
        assertEquals(45, curso.schedule().durationMin());
        assertEquals(LUNES_Y_JUEVES, curso.schedule().days());
        assertEquals(12, curso.capacity());
        assertEquals(2L, curso.facilityId());
        assertEquals(3L, curso.instructorId());
        assertEquals("COURSE", jdbc.queryForObject("SELECT type FROM `event` WHERE id = ?", String.class, id));
        assertEquals(72, jdbc.queryForObject("SELECT active_days FROM `event` WHERE id = ?", Integer.class, id));
    }

    private static List<Long> ids(List<Course> cursos) {
        return cursos.stream().map(Course::id).toList();
    }
}
