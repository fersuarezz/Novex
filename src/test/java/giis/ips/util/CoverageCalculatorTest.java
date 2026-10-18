package giis.ips.util;

import giis.ips.domain.model.team.CoverageDto;
import giis.ips.domain.model.team.DayCoverageDto;
import giis.ips.domain.model.team.TimeRangeDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverageCalculatorTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private static final Set<DayOfWeek> LUNES_A_SABADO = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);

    private final CoverageCalculator calculator =
            new CoverageCalculator(LocalTime.of(7, 0), LocalTime.of(22, 0), 8, 4);

    private static WorkdayDto jornada(WorkdayType tipo, int hora, Set<DayOfWeek> dias) {
        return new WorkdayDto(1L, tipo, LocalDate.of(2025, 1, 1), (LocalDate) null, LocalTime.of(hora, 0), dias, 1L);
    }

    private static TimeRangeDto hueco(int desde, int hasta) {
        return new TimeRangeDto(LocalTime.of(desde, 0), LocalTime.of(hasta, 0));
    }

    private static DayCoverageDto dia(CoverageDto cobertura, DayOfWeek dia) {
        return cobertura.days().stream().filter(d -> d.day() == dia).findFirst().orElseThrow();
    }

    @Test
    void losDiasDeAperturaSonDeLunesASabado() {
        assertEquals(List.copyOf(LUNES_A_SABADO), calculator.openingDays());
        assertEquals(List.copyOf(LUNES_A_SABADO),
                calculator.calculate(List.of()).days().stream().map(DayCoverageDto::day).toList());
    }

    @Test
    void sinJornadasTodoElHorarioEsUnHueco() {
        CoverageDto cobertura = calculator.calculate(List.of());

        assertFalse(cobertura.fullyCovered());
        assertTrue(cobertura.days().stream().allMatch(d -> d.gaps().equals(List.of(hueco(7, 22)))));
    }

    @Test
    void dosTurnosSolapadosCubrenTodoElDia() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.FULL_TIME, 7, LUNES_A_SABADO),
                jornada(WorkdayType.FULL_TIME, 14, LUNES_A_SABADO)));

        assertTrue(cobertura.fullyCovered());
    }

    @Test
    void turnosContiguosNoDejanHueco() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.FULL_TIME, 7, LUNES_A_SABADO),
                jornada(WorkdayType.FULL_TIME, 15, LUNES_A_SABADO)));

        assertTrue(cobertura.fullyCovered());
    }

    @Test
    void detectaHuecoEntreTurnosYAlFinal() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.PART_TIME, 7, LUNES_A_SABADO),
                jornada(WorkdayType.FULL_TIME, 12, LUNES_A_SABADO)));

        assertEquals(List.of(hueco(11, 12), hueco(20, 22)), dia(cobertura, DayOfWeek.MONDAY).gaps());
    }

    @Test
    void detectaHuecoAlPrincipio() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.FULL_TIME, 14, LUNES_A_SABADO)));

        assertEquals(List.of(hueco(7, 14)), dia(cobertura, DayOfWeek.TUESDAY).gaps());
    }

    @Test
    void elSabadoSinEmpleadosNoEstaCubierto() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.FULL_TIME, 7, LUNES_A_VIERNES),
                jornada(WorkdayType.FULL_TIME, 14, LUNES_A_VIERNES)));

        assertFalse(cobertura.fullyCovered());
        assertTrue(dia(cobertura, DayOfWeek.FRIDAY).covered());
        assertEquals(List.of(hueco(7, 22)), dia(cobertura, DayOfWeek.SATURDAY).gaps());
    }

    @Test
    void turnosFueraDelHorarioDeAperturaSeRecortan() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.FULL_TIME, 0, LUNES_A_SABADO),
                jornada(WorkdayType.FULL_TIME, 8, LUNES_A_SABADO),
                jornada(WorkdayType.FULL_TIME, 16, LUNES_A_SABADO)));

        assertTrue(cobertura.fullyCovered());
    }

    @Test
    void elDomingoNoSeTieneEnCuenta() {
        CoverageDto cobertura = calculator.calculate(List.of(
                jornada(WorkdayType.FULL_TIME, 7, EnumSet.of(DayOfWeek.SUNDAY))));

        assertTrue(cobertura.days().stream().noneMatch(d -> d.day() == DayOfWeek.SUNDAY));
    }

    // --- isShiftCovered ---

    @Test
    void unTurnoQueContieneAlOtroLoCubre() {
        WorkdayDto turno = jornada(WorkdayType.PART_TIME, 9, LUNES_A_VIERNES);

        assertTrue(calculator.isShiftCovered(turno,
                List.of(jornada(WorkdayType.FULL_TIME, 7, LUNES_A_VIERNES)), DayOfWeek.MONDAY));
    }

    @Test
    void unTurnoQueSoloSolapaEnParteNoLoCubre() {
        WorkdayDto turno = jornada(WorkdayType.PART_TIME, 9, LUNES_A_VIERNES);

        assertFalse(calculator.isShiftCovered(turno,
                List.of(jornada(WorkdayType.PART_TIME, 7, LUNES_A_VIERNES)), DayOfWeek.MONDAY));
    }

    @Test
    void variosTurnosEncadenadosCubrenElTurno() {
        WorkdayDto turno = jornada(WorkdayType.PART_TIME, 9, LUNES_A_VIERNES);

        assertTrue(calculator.isShiftCovered(turno, List.of(
                jornada(WorkdayType.PART_TIME, 7, LUNES_A_VIERNES),
                jornada(WorkdayType.PART_TIME, 11, LUNES_A_VIERNES)), DayOfWeek.MONDAY));
    }

    @Test
    void sinCompanerosElTurnoNoEstaCubierto() {
        WorkdayDto turno = jornada(WorkdayType.FULL_TIME, 8, LUNES_A_VIERNES);

        assertFalse(calculator.isShiftCovered(turno, List.of(), DayOfWeek.MONDAY));
    }

    @Test
    void lasHorasConElClubCerradoNoNecesitanCobertura() {
        WorkdayDto turno = jornada(WorkdayType.PART_TIME, 0, LUNES_A_VIERNES);   // de 0 a 4

        assertTrue(calculator.isShiftCovered(turno, List.of(), DayOfWeek.MONDAY));
    }

    @Test
    void elDomingoSiempreEstaCubierto() {
        WorkdayDto turno = jornada(WorkdayType.FULL_TIME, 8, EnumSet.of(DayOfWeek.SUNDAY));

        assertTrue(calculator.isShiftCovered(turno, List.of(), DayOfWeek.SUNDAY));
    }

    @Test
    void seConfiguraDesdeTexto() {
        CoverageCalculator desdeTexto = new CoverageCalculator("08:30", "20:00");

        assertEquals(new TimeRangeDto(LocalTime.of(8, 30), LocalTime.of(20, 0)), desdeTexto.openingHours());
    }

    private static final LocalDate DESDE = LocalDate.of(2026, 10, 4);
    private static final LocalDate HASTA = DESDE.plusDays(90);
    private static final LocalDate INICIO_CONTRATO = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN_CONTRATO = LocalDate.of(2027, 12, 31);

    private static WorkdayDto contrato(int hora, LocalDate inicio, LocalDate fin) {
        return new WorkdayDto(1L, WorkdayType.FULL_TIME, inicio, fin, LocalTime.of(hora, 0), LUNES_A_SABADO, 1L);
    }

    @Test
    void siTodaLaVentanaEstaCubiertaNoHayPrimerDiaSinCubrir() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(14, INICIO_CONTRATO, FIN_CONTRATO));

        assertEquals(Optional.empty(), calculator.firstUncoveredDate(jornadas, DESDE, HASTA));
    }

    @Test
    void sinJornadasElPrimerDiaDeLaVentanaYaNoEstaCubierto() {
        assertEquals(Optional.of(DESDE), calculator.firstUncoveredDate(List.of(), DESDE, HASTA));
    }

    @Test
    void devuelveElDiaSiguienteAlFinDelContratoQueDejaElHueco() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(14, INICIO_CONTRATO, LocalDate.of(2026, 10, 20)));

        assertEquals(Optional.of(LocalDate.of(2026, 10, 21)), calculator.firstUncoveredDate(jornadas, DESDE, HASTA));
    }

    @Test
    void unHuecoQueEmpiezaJustoDespuesDeLaVentanaNoCuenta() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(14, INICIO_CONTRATO, HASTA));

        assertEquals(Optional.empty(), calculator.firstUncoveredDate(jornadas, DESDE, HASTA));
    }

    @Test
    void unHuecoEnElUltimoDiaDeLaVentanaCuenta() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(14, INICIO_CONTRATO, HASTA.minusDays(1)));

        assertEquals(Optional.of(HASTA), calculator.firstUncoveredDate(jornadas, DESDE, HASTA));
    }

    @Test
    void unContratoQueEmpiezaDentroDeLaVentanaDejaHuecoHastaQueEmpieza() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(14, LocalDate.of(2026, 10, 10), FIN_CONTRATO));

        assertEquals(Optional.of(DESDE), calculator.firstUncoveredDate(jornadas, DESDE, HASTA));
        assertEquals(Optional.empty(),
                calculator.firstUncoveredDate(jornadas, LocalDate.of(2026, 10, 10), HASTA));
    }

    @Test
    void unContratoYaTerminadoNoCuentaParaLaCobertura() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, LocalDate.of(2026, 10, 3)),
                contrato(14, INICIO_CONTRATO, FIN_CONTRATO));

        assertEquals(Optional.of(DESDE), calculator.firstUncoveredDate(jornadas, DESDE, HASTA));
    }

    @Test
    void conUnaVentanaDeUnSoloDiaSoloSeEvaluaEseDia() {
        List<WorkdayDto> jornadas = List.of(
                contrato(7, INICIO_CONTRATO, FIN_CONTRATO),
                contrato(14, INICIO_CONTRATO, LocalDate.of(2026, 10, 20)));

        assertEquals(Optional.empty(), calculator.firstUncoveredDate(jornadas, DESDE, DESDE));
        assertEquals(Optional.of(LocalDate.of(2026, 10, 21)),
                calculator.firstUncoveredDate(jornadas, LocalDate.of(2026, 10, 21), LocalDate.of(2026, 10, 21)));
    }
}
