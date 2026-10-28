package giis.ips.domain.model.course;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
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

    private static CourseSchedule horario(LocalDate inicio, LocalDate fin, int hora, int minuto, int duracion,
                                          DayOfWeek primero, DayOfWeek... resto) {
        Set<DayOfWeek> dias = EnumSet.of(primero, resto);
        return new CourseSchedule(inicio, fin, LocalTime.of(hora, minuto), duracion, dias);
    }
}
