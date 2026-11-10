package giis.ips.domain.model.workday;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkdayDtoTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 1, 1);
    private static final LocalDate FIN = LocalDate.of(2026, 12, 31);

    private final WorkdayDto jornada = new WorkdayDto(1L, WorkdayType.FULL_TIME, INICIO, FIN,
            LocalTime.of(8, 0), Set.of(DayOfWeek.MONDAY), 7L);

    @Test
    void estaVigenteDuranteElContrato() {
        assertTrue(jornada.isActiveOn(LocalDate.of(2026, 6, 15)));
    }

    @Test
    void estaVigenteElPrimerYElUltimoDiaDelContrato() {
        assertTrue(jornada.isActiveOn(INICIO));
        assertTrue(jornada.isActiveOn(FIN));
    }

    @Test
    void noEstaVigenteAntesNiDespuesDelContrato() {
        assertFalse(jornada.isActiveOn(INICIO.minusDays(1)));
        assertFalse(jornada.isActiveOn(FIN.plusDays(1)));
    }

    @Test
    void solapaConUnRangoContenidoEnElContrato() {
        assertTrue(jornada.overlaps(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)));
    }

    @Test
    void solapaConUnRangoQueContieneAlContrato() {
        assertTrue(jornada.overlaps(INICIO.minusYears(1), FIN.plusYears(1)));
    }

    @Test
    void solapaSiSoloComparteElPrimerOElUltimoDia() {
        assertTrue(jornada.overlaps(INICIO.minusDays(10), INICIO));
        assertTrue(jornada.overlaps(FIN, FIN.plusDays(10)));
    }

    @Test
    void noSolapaConUnRangoAnteriorOPosterior() {
        assertFalse(jornada.overlaps(INICIO.minusDays(10), INICIO.minusDays(1)));
        assertFalse(jornada.overlaps(FIN.plusDays(1), FIN.plusDays(10)));
    }

    @Test
    void laJornadaCompletaAcabaOchoHorasDespuesDeEmpezar() {
        assertEquals(LocalTime.of(16, 0), jornada.endHour());
    }

    @Test
    void laMediaJornadaAcabaCuatroHorasDespuesDeEmpezar() {
        WorkdayDto media = new WorkdayDto(2L, WorkdayType.PART_TIME, INICIO, FIN,
                LocalTime.of(16, 0), Set.of(DayOfWeek.MONDAY), 7L);

        assertEquals(LocalTime.of(20, 0), media.endHour());
    }

    @Test
    void trabajaUnDiaActivoDentroDelContrato() {
        assertTrue(jornada.worksOn(LocalDate.of(2026, 6, 15))); // lunes
    }

    @Test
    void noTrabajaUnDiaDeLaSemanaQueNoEsActivo() {
        assertFalse(jornada.worksOn(LocalDate.of(2026, 6, 16))); // martes
    }

    @Test
    void noTrabajaUnDiaActivoFueraDelContrato() {
        assertFalse(jornada.worksOn(LocalDate.of(2027, 1, 4))); // lunes tras el contrato
    }

    @Test
    void cubreUnTramoDentroDelTurno() {
        assertTrue(jornada.covers(LocalTime.of(10, 0), LocalTime.of(11, 0)));
    }

    @Test
    void cubreUnTramoQueOcupaTodoElTurno() {
        assertTrue(jornada.covers(LocalTime.of(8, 0), LocalTime.of(16, 0)));
    }

    @Test
    void noCubreUnTramoQueEmpiezaAntesOAcabaDespuesDelTurno() {
        assertFalse(jornada.covers(LocalTime.of(7, 30), LocalTime.of(9, 0)));
        assertFalse(jornada.covers(LocalTime.of(15, 30), LocalTime.of(16, 30)));
    }
}
