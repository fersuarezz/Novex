package giis.ips.repository.event;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.event.EventDto;
import giis.ips.domain.model.event.EventType;
import giis.ips.service.event.EventDao;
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

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcEventDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/facility-map-test-data.sql"})
class JdbcEventDaoTest {

    private static final LocalDate DIA = LocalDate.of(2026, 11, 10);

    @Autowired
    private EventDao dao;

    @Test
    void getCoursesOnDevuelveLosCursillosDelDiaOrdenadosPorHora() {
        List<EventDto> cursillos = dao.getCoursesOn(DIA);

        assertEquals(List.of(2L, 1L), cursillos.stream().map(EventDto::id).toList());
    }

    @Test
    void getCoursesOnDevuelveLosDiasYCalculaLaHoraDeFinConLaDuracion() {
        EventDto natacion = dao.getCoursesOn(DIA).stream()
                .filter(e -> e.id() == 1)
                .findFirst().orElseThrow();

        assertEquals("Cursillo de natacion", natacion.name());
        assertEquals(EventType.COURSE, natacion.type());
        assertEquals(LocalDate.of(2026, 11, 2), natacion.startDate());
        assertEquals(LocalDate.of(2026, 11, 30), natacion.endDate());
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), natacion.activeDays());
        assertEquals(LocalTime.of(17, 0), natacion.startTime());
        assertEquals(LocalTime.of(18, 0), natacion.endTime());
        assertEquals(1L, natacion.facilityId());
    }

    @Test
    void getCoursesOnIncluyeLosCursillosQueEmpiezanOAcabanEseDia() {
        assertTrue(dao.getCoursesOn(LocalDate.of(2026, 11, 2)).stream().anyMatch(e -> e.id() == 1));
        assertTrue(dao.getCoursesOn(LocalDate.of(2026, 11, 30)).stream().anyMatch(e -> e.id() == 1));
    }

    @Test
    void getCoursesOnNoDevuelveCompeticiones() {
        assertTrue(dao.getCoursesOn(DIA).stream().noneMatch(e -> e.type() == EventType.COMPETITION));
    }

    @Test
    void getCoursesOnSoloDevuelveLosCursillosQueSeImpartenEseDiaDeLaSemana() {
        // El Pilates es de lunes, miércoles y viernes: no sale el martes 10, sí el miércoles 11
        assertTrue(dao.getCoursesOn(DIA).stream().noneMatch(e -> e.id() == 6));
        EventDto pilates = dao.getCoursesOn(LocalDate.of(2026, 11, 11)).stream()
                .filter(e -> e.id() == 6)
                .findFirst().orElseThrow();
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), pilates.activeDays());
    }

    @Test
    void getCoursesOnElDomingoNoHayCursillosDeLunesASabado() {
        assertTrue(dao.getCoursesOn(LocalDate.of(2026, 11, 15)).isEmpty());
    }

    @Test
    void getCoursesOnSinCursillosEseDiaDevuelveVacio() {
        assertTrue(dao.getCoursesOn(LocalDate.of(2026, 12, 15)).isEmpty());
    }
}
