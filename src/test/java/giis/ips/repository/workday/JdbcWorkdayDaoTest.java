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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void getActiveOnDeUnUsuarioSoloDevuelveSuJornadaVigente() {
        List<WorkdayDto> jornadas = dao.getActiveOn(10L, LocalDate.of(2026, 10, 4));

        assertEquals(List.of(3L), jornadas.stream().map(WorkdayDto::id).toList());
    }

    @Test
    void getActiveOnDeUnUsuarioSinContratoVigenteDevuelveListaVacia() {
        assertTrue(dao.getActiveOn(9L, LocalDate.of(2026, 10, 4)).isEmpty());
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
    void getOverlappingDevuelveLasJornadasDelUsuarioQueTocanElRango() {
        assertEquals(List.of(3L), idsSolapadas(10L, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)));
    }

    @Test
    void getOverlappingIncluyeElUltimoDiaDelContrato() {
        assertEquals(List.of(2L), idsSolapadas(10L, LocalDate.of(2025, 12, 31), LocalDate.of(2025, 12, 31)));
    }

    @Test
    void getOverlappingIncluyeElPrimerDiaDelContrato() {
        assertEquals(List.of(3L), idsSolapadas(10L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void getOverlappingDevuelveVariasOrdenadasPorFechaDeInicio() {
        assertEquals(List.of(2L, 3L), idsSolapadas(10L, LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 1)));
        assertEquals(List.of(1L, 4L), idsSolapadas(9L, LocalDate.of(2025, 1, 1), LocalDate.of(2027, 12, 31)));
    }

    @Test
    void getOverlappingSinSolapeDevuelveListaVacia() {
        assertTrue(dao.getOverlapping(10L, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31)).isEmpty());
    }

    @Test
    void getOverlappingNoDevuelveJornadasDeOtrosUsuarios() {
        assertTrue(dao.getOverlapping(9L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)).isEmpty());
    }

    @Test
    void getOverlappingConvierteLaJornadaADto() {
        WorkdayDto jornada = dao.getOverlapping(10L, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)).get(0);

        assertEquals(3L, jornada.id());
        assertEquals(10L, jornada.userId());
        assertEquals(LocalTime.of(14, 0), jornada.startHour());
        assertEquals(LocalDate.of(2026, 12, 31), jornada.contractEndDate());
        assertEquals(EnumSet.range(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY), jornada.activeDays());
    }

    @Test
    void updateCambiaTodosLosCamposDeLaJornada() {
        dao.update(new WorkdayDto(3L, WorkdayType.PART_TIME, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 11, 30),
                LocalTime.of(9, 0), MARTES_A_SABADO, 10L));

        WorkdayDto jornada = dao.getOverlapping(10L, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)).get(0);
        assertEquals(3L, jornada.id());
        assertEquals(WorkdayType.PART_TIME, jornada.type());
        assertEquals(LocalDate.of(2026, 2, 1), jornada.contractStartDate());
        assertEquals(LocalDate.of(2026, 11, 30), jornada.contractEndDate());
        assertEquals(LocalTime.of(9, 0), jornada.startHour());
        assertEquals(MARTES_A_SABADO, jornada.activeDays());
        assertEquals(62, mascaraGuardada(3L));
    }

    @Test
    void updateNoCambiaAlUsuarioDeLaJornadaNiTocaOtrasJornadas() {
        dao.update(new WorkdayDto(3L, WorkdayType.PART_TIME, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 11, 30),
                LocalTime.of(9, 0), MARTES_A_SABADO, 10L));

        assertEquals(10L, jdbc.queryForObject("SELECT user_id FROM workday WHERE id = 3", Long.class));
        WorkdayDto otra = dao.getOverlapping(10L, LocalDate.of(2025, 12, 31), LocalDate.of(2025, 12, 31)).get(0);
        assertEquals(2L, otra.id());
        assertEquals(WorkdayType.PART_TIME, otra.type());
        assertEquals(LocalTime.of(9, 0), otra.startHour());
        assertEquals(84, mascaraGuardada(2L));
    }

    @Test
    void deleteBorraSoloLaJornadaIndicada() {
        assertTrue(dao.delete(3L));

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM workday WHERE id = 3", Integer.class));
        assertEquals(List.of(1L, 4L, 2L),
                idsSolapadasDe(List.of(10L, 9L), LocalDate.of(2025, 1, 1), LocalDate.of(2027, 12, 31)));
    }

    @Test
    void deleteDeUnaJornadaInexistenteDevuelveFalseYNoHaceNada() {
        int antes = jdbc.queryForObject("SELECT COUNT(*) FROM workday", Integer.class);

        assertFalse(dao.delete(9999L));

        assertEquals(antes, jdbc.queryForObject("SELECT COUNT(*) FROM workday", Integer.class));
    }

    @Test
    void getOverlappingPorUsuariosDevuelveLasJornadasDeTodosQueTocanElRango() {
        assertEquals(List.of(1L, 2L, 3L),
                idsSolapadasDe(List.of(9L, 10L), LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void getOverlappingPorUsuariosFiltraPorElRango() {
        assertEquals(List.of(3L),
                idsSolapadasDe(List.of(9L, 10L), LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)));
    }

    @Test
    void getOverlappingPorUsuariosOrdenaPorUsuarioYFechaDeInicio() {
        assertEquals(List.of(1L, 4L, 2L, 3L),
                idsSolapadasDe(List.of(10L, 9L), LocalDate.of(2025, 1, 1), LocalDate.of(2027, 12, 31)));
    }

    @Test
    void getOverlappingPorUsuariosNoDevuelveJornadasDeOtrosUsuarios() {
        assertTrue(dao.getOverlapping(List.of(9L), LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30)).isEmpty());
    }

    @Test
    void getOverlappingSinUsuariosDevuelveListaVacia() {
        assertTrue(dao.getOverlapping(List.<Long>of(), LocalDate.of(2025, 1, 1), LocalDate.of(2027, 12, 31)).isEmpty());
    }

    @Test
    void getAllByUsersDevuelveTodasLasJornadasPasadasVigentesYFuturas() {
        assertEquals(List.of(1L, 4L, 2L, 3L), idsDe(List.of(10L, 9L)));
    }

    @Test
    void getAllByUsersSoloDevuelveLasDeLosUsuariosIndicados() {
        assertEquals(List.of(2L, 3L), idsDe(List.of(10L)));
    }

    @Test
    void getAllByUsersSinUsuariosDevuelveListaVacia() {
        assertTrue(dao.getAllByUsers(List.of()).isEmpty());
    }

    @Test
    void getAllByUsersDeUnUsuarioSinJornadasDevuelveListaVacia() {
        assertTrue(dao.getAllByUsers(List.of(2L)).isEmpty());
    }

    private List<Long> idsDe(List<Long> userIds) {
        return dao.getAllByUsers(userIds).stream().map(WorkdayDto::id).toList();
    }

    private List<Long> idsSolapadasDe(List<Long> userIds, LocalDate desde, LocalDate hasta) {
        return dao.getOverlapping(userIds, desde, hasta).stream().map(WorkdayDto::id).toList();
    }

    private List<Long> idsSolapadas(long userId, LocalDate desde, LocalDate hasta) {
        return dao.getOverlapping(userId, desde, hasta).stream().map(WorkdayDto::id).toList();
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
