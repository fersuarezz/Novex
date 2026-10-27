package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardPeriodTest {

    // --- Semana (lunes a domingo) ---

    @Test
    void laSemanaDeUnMiercolesVaDelLunesAlDomingo() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)),
                DashboardPeriod.WEEK.rangeContaining(LocalDate.of(2026, 10, 21)));
    }

    @Test
    void elLunesEmpiezaSuPropiaSemana() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)),
                DashboardPeriod.WEEK.rangeContaining(LocalDate.of(2026, 10, 19)));
    }

    @Test
    void elDomingoPerteneceALaSemanaQueTermina() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 25)),
                DashboardPeriod.WEEK.rangeContaining(LocalDate.of(2026, 10, 25)));
    }

    @Test
    void laSemanaPuedeCruzarElFinDeMes() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 26), LocalDate.of(2026, 11, 1)),
                DashboardPeriod.WEEK.rangeContaining(LocalDate.of(2026, 10, 28)));
    }

    @Test
    void laSemanaPuedeCruzarElFinDeAnio() {
        assertEquals(new DateRange(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3)),
                DashboardPeriod.WEEK.rangeContaining(LocalDate.of(2027, 1, 1)));
    }

    // --- Mes ---

    @Test
    void elMesVaDelPrimeroAlUltimoDia() {
        assertEquals(new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)),
                DashboardPeriod.MONTH.rangeContaining(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void febreroTieneVeintiochoDiasEnAnioNormal() {
        assertEquals(new DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)),
                DashboardPeriod.MONTH.rangeContaining(LocalDate.of(2026, 2, 10)));
    }

    @Test
    void febreroTieneVeintinueveDiasEnAnioBisiesto() {
        assertEquals(new DateRange(LocalDate.of(2028, 2, 1), LocalDate.of(2028, 2, 29)),
                DashboardPeriod.MONTH.rangeContaining(LocalDate.of(2028, 2, 10)));
    }

    // --- Año ---

    @Test
    void elAnioVaDelUnoDeEneroAlTreintaYUnoDeDiciembre() {
        assertEquals(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)),
                DashboardPeriod.YEAR.rangeContaining(LocalDate.of(2026, 6, 15)));
    }

    @Test
    void elAnioBisiestoTerminaElTreintaYUnoDeDiciembre() {
        assertEquals(new DateRange(LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 31)),
                DashboardPeriod.YEAR.rangeContaining(LocalDate.of(2028, 12, 31)));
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
