package giis.ips.repository.workday;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.workday.WorkdayDao;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcWorkdayDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
class JdbcWorkdayDaoTest {

    @Autowired
    private WorkdayDao dao;

    @Test
    void soloDevuelveLasJornadasVigentesEnLaFecha() {
        List<WorkdayDto> jornadas = dao.getActiveOn(List.of(9L, 10L), LocalDate.of(2026, 10, 4));

        assertEquals(List.of(1L, 3L), jornadas.stream().map(WorkdayDto::id).toList());
    }

    @Test
    void incluyeLasJornadasQueTerminanEseDia() {
        List<WorkdayDto> jornadas = dao.getActiveOn(List.of(10L), LocalDate.of(2025, 12, 31));

        assertEquals(List.of(2L), jornadas.stream().map(WorkdayDto::id).toList());
    }

    @Test
    void convierteLaJornadaADto() {
        WorkdayDto jornada = dao.getActiveOn(List.of(10L), LocalDate.of(2026, 10, 4)).get(0);

        assertEquals(10L, jornada.userId());
        assertEquals(WorkdayType.FULL_TIME, jornada.type());
        assertEquals(LocalTime.of(14, 0), jornada.startHour());
        assertEquals(EnumSet.range(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY), jornada.activeDays());
    }

    @Test
    void sinUsuariosDevuelveListaVacia() {
        assertTrue(dao.getActiveOn(List.of(), LocalDate.of(2026, 10, 4)).isEmpty());
    }

    @Test
    void convierteElMapaDeBitsDeDias() {
        assertEquals(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), JdbcWorkdayDao.toDays(124));
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), JdbcWorkdayDao.toDays(84));
        assertEquals(EnumSet.of(DayOfWeek.SATURDAY), JdbcWorkdayDao.toDays(2));
        assertEquals(EnumSet.of(DayOfWeek.SUNDAY), JdbcWorkdayDao.toDays(1));
        assertTrue(JdbcWorkdayDao.toDays(0).isEmpty());
    }
}
