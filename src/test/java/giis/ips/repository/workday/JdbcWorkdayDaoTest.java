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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcWorkdayDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/users-test-data.sql"})
class JdbcWorkdayDaoTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private static final Set<DayOfWeek> MARTES_A_SABADO = Set.of(
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    @Autowired
    private WorkdayDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void lunesAViernesSeGuardaComo124() {
        long id = dao.create(workday(LUNES_A_VIERNES, null));

        assertEquals(124, mascaraGuardada(id));
    }

    @Test
    void martesASabadoSeGuardaComo62() {
        long id = dao.create(workday(MARTES_A_SABADO, null));

        assertEquals(62, mascaraGuardada(id));
    }

    @Test
    void sinFechaDeFinSeGuardaNull() {
        long id = dao.create(workday(LUNES_A_VIERNES, null));

        assertNull(fechaFinGuardada(id));
    }

    @Test
    void conFechaDeFinSeGuardaLaFecha() {
        LocalDate fin = LocalDate.of(2026, 12, 31);
        long id = dao.create(workday(LUNES_A_VIERNES, fin));

        assertEquals(fin, fechaFinGuardada(id));
    }

    private WorkdayDto workday(Set<DayOfWeek> dias, LocalDate fechaFin) {
        return new WorkdayDto(
                null,
                WorkdayType.FULL_TIME,
                LocalDate.of(2026, 1, 5),
                fechaFin,
                LocalTime.of(8, 0),
                dias,
                2L
        );
    }

    private int mascaraGuardada(long id) {
        Integer mascara = jdbc.queryForObject("SELECT activeDays FROM workday WHERE id = ?", Integer.class, id);
        assertNotNull(mascara);
        return mascara;
    }

    private LocalDate fechaFinGuardada(long id) {
        return jdbc.queryForObject("SELECT contractEndDate FROM workday WHERE id = ?", LocalDate.class, id);
    }
}
