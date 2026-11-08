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
    void elLunesLaSemanaEsSoloEseDia() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 19)),
                DashboardPeriod.WEEK.rangeUpTo(LocalDate.of(2026, 10, 19)));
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
    void elMesVaDelDiaUnoHastaHoy() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15)),
                DashboardPeriod.MONTH.rangeUpTo(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void elDiaUnoElMesEsSoloEseDia() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1)),
                DashboardPeriod.MONTH.rangeUpTo(LocalDate.of(2026, 10, 1)));
    }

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

    @Test
    void elTreintaYUnoDeDiciembreDeUnBisiestoElAnioEstaCompleto() {
        assertEquals(new DateRange(LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 31)),
                DashboardPeriod.YEAR.rangeUpTo(LocalDate.of(2028, 12, 31)));
    }

    // --- shift ---

    @Test
    void shiftMueveLaFechaTantosPeriodosComoSeIndique() {
        LocalDate fecha = LocalDate.of(2026, 10, 19);

        assertEquals(LocalDate.of(2026, 10, 26), DashboardPeriod.WEEK.shift(fecha, 1));
        assertEquals(LocalDate.of(2026, 9, 19), DashboardPeriod.MONTH.shift(fecha, -1));
        assertEquals(LocalDate.of(2028, 10, 19), DashboardPeriod.YEAR.shift(fecha, 2));
    }

    @Test
    void shiftCeroDevuelveLaMismaFecha() {
        LocalDate fecha = LocalDate.of(2026, 10, 19);

        assertEquals(fecha, DashboardPeriod.MONTH.shift(fecha, 0));
    }

    @Test
    void shiftDesdeElPrimerDiaDelMesCruzaElFinDeAnio() {
        assertEquals(LocalDate.of(2027, 1, 1), DashboardPeriod.MONTH.shift(LocalDate.of(2026, 12, 1), 1));
        assertEquals(LocalDate.of(2025, 12, 1), DashboardPeriod.MONTH.shift(LocalDate.of(2026, 1, 1), -1));
    }

    @Test
    void shiftDesdeElUltimoDiaDelMesPuedePerderDias() {
        // Por eso la navegación del dashboard desplaza siempre desde range.from(), nunca desde range.to()
        assertEquals(LocalDate.of(2026, 2, 28), DashboardPeriod.MONTH.shift(LocalDate.of(2026, 1, 31), 1));
    }
}
