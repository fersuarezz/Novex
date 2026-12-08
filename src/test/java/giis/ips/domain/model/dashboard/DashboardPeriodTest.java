package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** El rango va desde el inicio del periodo en curso hasta hoy incluido. */
class DashboardPeriodTest {

    // --- Semana (desde el lunes) ---

    @Test
    void unMiercolesLaSemanaVaDelLunesAlMiercoles() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 21)),
                DashboardPeriod.WEEK.rangeUpTo(LocalDate.of(2026, 10, 21)));
    }

    @Test
    void elDomingoLaSemanaEstaCompleta() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)),
                DashboardPeriod.WEEK.rangeUpTo(LocalDate.of(2026, 10, 25)));
    }

    @Test
    void laSemanaPuedeEmpezarElMesAnterior() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 26), LocalDate.of(2026, 11, 1)),
                DashboardPeriod.WEEK.rangeUpTo(LocalDate.of(2026, 11, 1)));
    }

    @Test
    void laSemanaPuedeEmpezarElAnioAnterior() {
        assertEquals(new DateRange(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 1)),
                DashboardPeriod.WEEK.rangeUpTo(LocalDate.of(2027, 1, 1)));
    }

    // --- Mes ---

    @Test
    void elUltimoDiaDeFebreroBisiestoElMesEstaCompleto() {
        assertEquals(new DateRange(LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)),
                DashboardPeriod.MONTH.rangeUpTo(LocalDate.of(2028, 2, 29)));
    }

    // --- Año ---

    @Test
    void elAnioVaDelUnoDeEneroHastaHoy() {
        assertEquals(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 15)),
                DashboardPeriod.YEAR.rangeUpTo(LocalDate.of(2026, 6, 15)));
    }

    // --- shift ---

    @Test
    void shiftMueveLaFechaTantosPeriodosComoSeIndique() {
        LocalDate fecha = LocalDate.of(2026, 10, 19);

        assertEquals(LocalDate.of(2026, 10, 26), DashboardPeriod.WEEK.shift(fecha, 1));
        assertEquals(LocalDate.of(2026, 9, 19), DashboardPeriod.MONTH.shift(fecha, -1));
        assertEquals(LocalDate.of(2028, 10, 19), DashboardPeriod.YEAR.shift(fecha, 2));
    }

}
