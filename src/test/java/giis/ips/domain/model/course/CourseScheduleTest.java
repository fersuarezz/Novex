package giis.ips.domain.model.course;

import giis.ips.domain.model.repair.RepairOrderDto;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseScheduleTest {

    // 2 de noviembre de 2026 es lunes
    private static final LocalDate LUNES_2_NOV = LocalDate.of(2026, 11, 2);

    @Test
    void laHoraDeFinEsLaDeInicioMasLaDuracion() {
        assertEquals(LocalTime.of(18, 30), horario(LUNES_2_NOV, LUNES_2_NOV.plusDays(30), 17, 0, 90, MONDAY).endTime());
    }

    @Test
    void lasSesionesSonLosDiasElegidosEntreLasFechasIncluyendoLosExtremos() {
        CourseSchedule horario = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 13), 17, 0, 60, MONDAY, WEDNESDAY, FRIDAY);

        assertEquals(List.of(
                LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 6),
                LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 11), LocalDate.of(2026, 11, 13)),
                horario.sessionDates().toList());
    }

    @Test
    void siNingunDiaCaeEntreLasFechasNoHaySesiones() {
        assertTrue(horario(LUNES_2_NOV, LUNES_2_NOV.plusDays(1), 17, 0, 60, FRIDAY).sessionDates().findAny().isEmpty());
    }

    @Test
    void solapanSiCoincideUnDiaConSesionYSeCruzanLasHoras() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 17, 0, 60, MONDAY, WEDNESDAY);
        CourseSchedule b = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 17, 30, 60, WEDNESDAY, FRIDAY);

        assertTrue(a.overlaps(b));
        assertTrue(b.overlaps(a));
    }

    @Test
    void noSolapanSiNoComparteNingunDiaDeLaSemana() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 17, 0, 60, MONDAY, WEDNESDAY);
        CourseSchedule b = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 17, 0, 60, TUESDAY, THURSDAY);

        assertFalse(a.overlaps(b));
    }

    @Test
    void noSolapanSiUnoAcabaCuandoEmpiezaElOtro() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 17, 0, 60, MONDAY);
        CourseSchedule b = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 18, 0, 60, MONDAY);

        assertFalse(a.overlaps(b));
        assertFalse(b.overlaps(a));
    }

    @Test
    void solapanSiUnoEmpiezaAntesDeQueAcabeElOtro() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 17, 0, 60, MONDAY);
        CourseSchedule b = horario(LUNES_2_NOV, LocalDate.of(2026, 12, 18), 16, 30, 60, MONDAY);

        assertTrue(a.overlaps(b));
    }

    @Test
    void noSolapanSiSusFechasNoCoinciden() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 30), 17, 0, 60, MONDAY);
        CourseSchedule b = horario(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 17, 0, 60, MONDAY);

        assertFalse(a.overlaps(b));
    }

    @Test
    void solapanSiSoloComparteElUltimoDia() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 30), 17, 0, 60, MONDAY);
        CourseSchedule b = horario(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 31), 17, 0, 60, MONDAY);

        assertTrue(a.overlaps(b));
    }

    @Test
    void noSolapanSiLosRangosDeFechasSeCruzanPeroNoHayUnDiaEnComun() {
        // Comparten el martes 3, pero ninguno de los dos tiene sesión ese día
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 3), 17, 0, 60, MONDAY);
        CourseSchedule b = horario(LocalDate.of(2026, 11, 3), LocalDate.of(2026, 12, 1), 17, 0, 60, MONDAY);

        assertFalse(a.overlaps(b));
    }

    @Test
    void lasSesionesEntreDosInstantesSonLasQueCoincidenEnAlgunMomento() {
        CourseSchedule horario = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 13), 17, 0, 60, MONDAY, WEDNESDAY);

        assertEquals(List.of(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 4)),
                horario.sessionDatesBetween(LUNES_2_NOV.atTime(17, 59), LocalDate.of(2026, 11, 4).atTime(17, 1)).toList());
    }

    @Test
    void unaSesionQueEmpiezaAlTerminarElPeriodoOTerminaAlEmpezarNoCoincide() {
        CourseSchedule horario = horario(LUNES_2_NOV, LUNES_2_NOV, 17, 0, 60, MONDAY);

        assertEquals(List.of(), horario.sessionDatesBetween(LUNES_2_NOV.atTime(16, 0), LUNES_2_NOV.atTime(17, 0)).toList());
        assertEquals(List.of(), horario.sessionDatesBetween(LUNES_2_NOV.atTime(18, 0), LUNES_2_NOV.atTime(19, 0)).toList());
    }

    @Test
    void lasSesionesQueEmpiezanEntreDosInstantesExcluyenLaQueYaEstabaEnMarcha() {
        CourseSchedule horario = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 13), 17, 0, 60, MONDAY, WEDNESDAY);

        assertEquals(List.of(LocalDate.of(2026, 11, 4)), horario
                .sessionDatesStartingBetween(LUNES_2_NOV.atTime(17, 30), LocalDate.of(2026, 11, 4).atTime(17, 30)).toList());
    }

    @Test
    void unaSesionEstaCanceladaSoloEnLaFechaEnQueCoincideConUnaOrden() {
        CourseSchedule horario = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 13), 17, 0, 60, MONDAY, WEDNESDAY);
        RepairOrderDto orden = orden(LUNES_2_NOV.atTime(16, 0), LUNES_2_NOV.atTime(17, 30), null);

        assertTrue(horario.isCancelledOn(LUNES_2_NOV, List.of(orden)));
        assertFalse(horario.isCancelledOn(LocalDate.of(2026, 11, 4), List.of(orden)));
        assertFalse(horario.isCancelledOn(LocalDate.of(2026, 11, 3), List.of(orden)));
        assertFalse(horario.isCancelledOn(LUNES_2_NOV, List.of()));
    }

    @Test
    void lasFechasCompartidasSonLasQueTienenSesionEnLosDosConLasHorasCruzadas() {
        CourseSchedule a = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 13), 17, 0, 60, MONDAY, WEDNESDAY);
        CourseSchedule b = horario(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 30), 17, 30, 60, WEDNESDAY, FRIDAY);

        assertEquals(List.of(LocalDate.of(2026, 11, 4), LocalDate.of(2026, 11, 11)), a.sharedDates(b).toList());
    }

    @Test
    void lasSesionesCanceladasSonLasQueCoincidenConAlgunaOrdenHastaSuFinReal() {
        CourseSchedule horario = horario(LUNES_2_NOV, LocalDate.of(2026, 11, 13), 17, 0, 60, MONDAY, WEDNESDAY, FRIDAY);
        RepairOrderDto enCurso = orden(LUNES_2_NOV.atTime(16, 0), LocalDate.of(2026, 11, 4).atTime(17, 30), null);
        RepairOrderDto cerradaAntes = orden(LocalDate.of(2026, 11, 6).atTime(10, 0),
                LocalDate.of(2026, 11, 9).atTime(10, 0), LocalDate.of(2026, 11, 6).atTime(12, 0));

        assertEquals(Set.of(LUNES_2_NOV, LocalDate.of(2026, 11, 4)), horario.cancelledBy(List.of(enCurso, cerradaAntes)));
    }

    @Test
    void sinOrdenesNoHaySesionesCanceladas() {
        assertEquals(Set.of(), horario(LUNES_2_NOV, LUNES_2_NOV.plusDays(30), 17, 0, 60, MONDAY).cancelledBy(List.of()));
    }

    private static RepairOrderDto orden(LocalDateTime inicio, LocalDateTime fin, LocalDateTime cierre) {
        return new RepairOrderDto(1L, 3L, 1L, 9L, "Cambiar el cristal", 2, inicio.minusDays(1), inicio, fin, cierre, null);
    }

    private static CourseSchedule horario(LocalDate inicio, LocalDate fin, int hora, int minuto, int duracion,
                                          DayOfWeek primero, DayOfWeek... resto) {
        Set<DayOfWeek> dias = EnumSet.of(primero, resto);
        return new CourseSchedule(inicio, fin, LocalTime.of(hora, minuto), duracion, dias);
    }
}
