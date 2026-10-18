package giis.ips.service.workday;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorkdayValidatorTest {

    private static final Set<DayOfWeek> LUNES_A_VIERNES = Set.of(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    private static final Set<DayOfWeek> MARTES_A_SABADO = Set.of(
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

    private static final LocalDate INICIO = LocalDate.of(2026, 1, 1);

    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    private final WorkdayValidator validator =
            new WorkdayValidator(new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)));

    @Test
    void lunesAViernesEsValido() {
        assertDoesNotThrow(() -> validator.validate(jornada(LUNES_A_VIERNES, LocalTime.of(8, 0), WorkdayType.FULL_TIME, FIN)));
    }

    @Test
    void martesASabadoEsValido() {
        assertDoesNotThrow(() -> validator.validate(jornada(MARTES_A_SABADO, LocalTime.of(8, 0), WorkdayType.FULL_TIME, FIN)));
    }

    @Test
    void otrosDiasSonInvalidos() {
        Set<DayOfWeek> lunesASabado = Set.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

        assertError("workday.invalidActiveDaysPeriod",
                jornada(lunesASabado, LocalTime.of(8, 0), WorkdayType.FULL_TIME, FIN));
    }

    @Test
    void sinDiasEsInvalido() {
        assertError("workday.invalidActiveDaysPeriod",
                jornada(Set.of(), LocalTime.of(8, 0), WorkdayType.FULL_TIME, FIN));
    }

    @Test
    void horaDeEntradaConMinutosEsInvalida() {
        assertError("workday.invalidStartTimeMinutes",
                jornada(LUNES_A_VIERNES, LocalTime.of(9, 30), WorkdayType.FULL_TIME, FIN));
    }

    @Test
    void entradaAntesDeAperturaEsInvalida() {
        assertError("workday.invalidStartTime",
                jornada(LUNES_A_VIERNES, LocalTime.of(7, 0), WorkdayType.FULL_TIME, FIN));
    }

    @Test
    void entradaEnElMomentoDeAperturaEsValida() {
        assertDoesNotThrow(() -> validator.validate(jornada(LUNES_A_VIERNES, LocalTime.of(8, 0), WorkdayType.PART_TIME, FIN)));
    }

    @Test
    void salidaDespuesDeCierreEsInvalida() {
        assertError("workday.invalidEndTime",
                jornada(LUNES_A_VIERNES, LocalTime.of(15, 0), WorkdayType.FULL_TIME, FIN));
    }

    @Test
    void salidaJustoALaHoraDeCierreEsValida() {
        assertDoesNotThrow(() -> validator.validate(jornada(LUNES_A_VIERNES, LocalTime.of(14, 0), WorkdayType.FULL_TIME, FIN)));
    }

    @Test
    void jornadaQueCruzaMedianocheEsInvalida() {
        assertError("workday.invalidEndTime",
                jornada(LUNES_A_VIERNES, LocalTime.of(20, 0), WorkdayType.FULL_TIME, FIN));
    }

    @Test
    void finDeContratoAnteriorAlInicioEsInvalido() {
        assertError("workday.invalidContractEndDate",
                jornada(LUNES_A_VIERNES, LocalTime.of(8, 0), WorkdayType.FULL_TIME, INICIO.minusDays(1)));
    }

    @Test
    void contratoDeUnSoloDiaEsValido() {
        assertDoesNotThrow(() -> validator.validate(jornada(LUNES_A_VIERNES, LocalTime.of(8, 0), WorkdayType.FULL_TIME, INICIO)));
    }

    private WorkdayDto jornada(Set<DayOfWeek> dias, LocalTime entrada, WorkdayType tipo, LocalDate fin) {
        return new WorkdayDto(null, tipo, INICIO, fin, entrada, dias, null);
    }

    private void assertError(String clave, WorkdayDto jornada) {
        ValidationException error = assertThrows(ValidationException.class, () -> validator.validate(jornada));
        assertEquals(clave, error.getKey());
    }
}
