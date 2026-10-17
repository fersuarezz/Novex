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
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcWorkdayDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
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
        long id = dao.create(workday(LUNES_A_VIERNES, LocalDate.of(2026, 12, 31)));

        assertEquals(124, mascaraGuardada(id));
    }

    @Test
    void martesASabadoSeGuardaComo62() {
        long id = dao.create(workday(MARTES_A_SABADO, LocalDate.of(2026, 12, 31)));

        assertEquals(62, mascaraGuardada(id));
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

    @Test
    void soloDevuelveLasJornadasVigentesEnLaFecha() {
        List<WorkdayDto> jornadas = dao.getActiveOn(List.of(9L, 10L), LocalDate.of(2026, 10, 4));

        assertEquals(List.of(3L), jornadas.stream().map(WorkdayDto::id).toList());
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
    void getActiveOnSinUsuariosDevuelveLasJornadasVigentesDeTodos() {
        assertEquals(List.of(3L), idsVigentesEl(LocalDate.of(2026, 10, 4)));
    }

    @Test
    void getActiveOnSinUsuariosIncluyeElUltimoDiaDelContrato() {
        assertEquals(List.of(1L, 2L), idsVigentesEl(LocalDate.of(2025, 12, 31)));
    }

    @Test
    void getActiveOnSinUsuariosIncluyeElPrimerDiaDelContrato() {
        assertEquals(List.of(3L), idsVigentesEl(LocalDate.of(2026, 1, 1)));
    }

    @Test
    void getActiveOnSinUsuariosNoDevuelveNadaSiNingunContratoEstaVigente() {
        assertTrue(dao.getActiveOn(LocalDate.of(2024, 1, 1)).isEmpty());
    }

    private List<Long> idsVigentesEl(LocalDate fecha) {
        return dao.getActiveOn(fecha).stream().map(WorkdayDto::id).sorted().toList();
    }

    @Test
    void getActiveBetweenDevuelveLasJornadasQueSeSolapanConElRango() {
        assertEquals(List.of(1L, 2L, 3L), idsEntre(List.of(9L, 10L), LocalDate.of(2025, 12, 1), LocalDate.of(2026, 1, 15)));
        assertEquals(List.of(3L), idsEntre(List.of(9L, 10L), LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)));
    }

    @Test
    void getActiveBetweenIncluyeLosContratosQueEmpiezanOTerminanEnLosExtremos() {
        assertEquals(List.of(1L, 2L), idsEntre(List.of(9L, 10L), LocalDate.of(2025, 12, 31), LocalDate.of(2025, 12, 31)));
        assertEquals(List.of(3L), idsEntre(List.of(10L), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void getActiveBetweenSoloDevuelveLasJornadasDeLosUsuariosIndicados() {
        assertEquals(List.of(1L), idsEntre(List.of(9L), LocalDate.of(2025, 12, 1), LocalDate.of(2026, 1, 15)));
    }

    @Test
    void getActiveBetweenSinUsuariosDevuelveListaVacia() {
        assertTrue(dao.getActiveBetween(List.of(), LocalDate.of(2025, 1, 1), LocalDate.of(2027, 12, 31)).isEmpty());
    }

    private List<Long> idsEntre(List<Long> usuarios, LocalDate inicio, LocalDate fin) {
        return dao.getActiveBetween(usuarios, inicio, fin).stream().map(WorkdayDto::id).sorted().toList();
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
