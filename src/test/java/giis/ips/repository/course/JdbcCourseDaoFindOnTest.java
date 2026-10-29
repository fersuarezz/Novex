package giis.ips.repository.course;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.course.Course;
import giis.ips.service.course.CourseDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link CourseDao#findOn(LocalDate)} con los datos del mapa de instalaciones.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcCourseDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/facility-map-test-data.sql"})
class JdbcCourseDaoFindOnTest {

    private static final LocalDate DIA = LocalDate.of(2026, 11, 10);

    @Autowired
    private CourseDao dao;

    @Test
    void findOnDevuelveLosCursillosDelDiaOrdenadosPorHora() {
        assertEquals(List.of(2L, 1L), ids(dao.findOn(DIA)));
    }

    @Test
    void findOnDevuelveElHorarioDelCursillo() {
        Course natacion = dao.findOn(DIA).stream()
                .filter(c -> c.id() == 1)
                .findFirst().orElseThrow();

        assertEquals("Cursillo de natacion", natacion.name());
        assertEquals(LocalDate.of(2026, 11, 2), natacion.schedule().startDate());
        assertEquals(LocalDate.of(2026, 11, 30), natacion.schedule().endDate());
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), natacion.schedule().days());
        assertEquals(LocalTime.of(17, 0), natacion.schedule().startTime());
        assertEquals(LocalTime.of(18, 0), natacion.schedule().endTime());
        assertEquals(1L, natacion.facilityId());
    }

    @Test
    void findOnIncluyeLosCursillosQueEmpiezanOAcabanEseDia() {
        assertTrue(ids(dao.findOn(LocalDate.of(2026, 11, 2))).contains(1L));
        assertTrue(ids(dao.findOn(LocalDate.of(2026, 11, 30))).contains(1L));
    }

    @Test
    void findOnNoDevuelveCompeticiones() {
        // El 5 es un torneo de pádel ese mismo día
        assertFalse(ids(dao.findOn(DIA)).contains(5L));
    }

    @Test
    void findOnSoloDevuelveLosCursillosQueSeImpartenEseDiaDeLaSemana() {
        // El Pilates es de lunes, miércoles y viernes: no sale el martes 10, sí el miércoles 11
        assertFalse(ids(dao.findOn(DIA)).contains(6L));
        assertTrue(ids(dao.findOn(LocalDate.of(2026, 11, 11))).contains(6L));
    }

    @Test
    void findOnElDomingoNoHayCursillosDeLunesASabado() {
        assertTrue(dao.findOn(LocalDate.of(2026, 11, 15)).isEmpty());
    }

    @Test
    void findOnSinCursillosEseDiaDevuelveVacio() {
        assertTrue(dao.findOn(LocalDate.of(2026, 12, 15)).isEmpty());
    }

    private static List<Long> ids(List<Course> courses) {
        return courses.stream().map(Course::id).toList();
    }
}
