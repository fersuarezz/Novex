package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardDtoTest {

    private static DashboardDto dashboardOf(DashboardPeriod period, LocalDate date) {
        return new DashboardDto(period, period.rangeContaining(date), List.of());
    }

    @Test
    void elMesAnteriorYSiguienteEmpiezanElDiaUno() {
        DashboardDto octubre = dashboardOf(DashboardPeriod.MONTH, LocalDate.of(2026, 10, 15));

        assertEquals(LocalDate.of(2026, 9, 1), octubre.previousDate());
        assertEquals(LocalDate.of(2026, 11, 1), octubre.nextDate());
    }

    @Test
    void desdeUnMesDeTreintaDiasElSiguienteEmpiezaElUno() {
        // Desplazar el último día (30 nov) daría el 30 dic y perdería el 31
        DashboardDto noviembre = dashboardOf(DashboardPeriod.MONTH, LocalDate.of(2026, 11, 15));

        assertEquals(LocalDate.of(2026, 12, 1), noviembre.nextDate());
        assertEquals(LocalDate.of(2026, 10, 1), noviembre.previousDate());
    }

    @Test
    void desdeFebreroElSiguienteEmpiezaElUnoDeMarzo() {
        DashboardDto febrero = dashboardOf(DashboardPeriod.MONTH, LocalDate.of(2026, 2, 10));

        assertEquals(LocalDate.of(2026, 3, 1), febrero.nextDate());
        assertEquals(LocalDate.of(2026, 1, 1), febrero.previousDate());
    }

    @Test
    void elMesCruzaElFinDeAnio() {
        assertEquals(LocalDate.of(2027, 1, 1),
                dashboardOf(DashboardPeriod.MONTH, LocalDate.of(2026, 12, 20)).nextDate());
        assertEquals(LocalDate.of(2025, 12, 1),
                dashboardOf(DashboardPeriod.MONTH, LocalDate.of(2026, 1, 20)).previousDate());
    }

    @Test
    void laSemanaAnteriorYSiguienteEmpiezanElLunes() {
        DashboardDto semana = dashboardOf(DashboardPeriod.WEEK, LocalDate.of(2026, 10, 21));

        assertEquals(LocalDate.of(2026, 10, 12), semana.previousDate());
        assertEquals(LocalDate.of(2026, 10, 26), semana.nextDate());
    }

    @Test
    void elAnioAnteriorYSiguienteEmpiezanElUnoDeEnero() {
        DashboardDto anio = dashboardOf(DashboardPeriod.YEAR, LocalDate.of(2026, 6, 15));

        assertEquals(LocalDate.of(2025, 1, 1), anio.previousDate());
        assertEquals(LocalDate.of(2027, 1, 1), anio.nextDate());
    }

    @Test
    void lasFechasDeNavegacionDevuelvenElPeriodoContiguoCompleto() {
        DashboardPeriod mes = DashboardPeriod.MONTH;
        DashboardDto noviembre = dashboardOf(mes, LocalDate.of(2026, 11, 15));

        assertEquals(new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)),
                mes.rangeContaining(noviembre.nextDate()));
    }
}
