package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartDtoTest {

    private static ChartPointDto point(long value) {
        return ChartPointDto.literal("p" + value, BigDecimal.valueOf(value), null);
    }

    private static ChartDto chart(long... values) {
        return new ChartDto(ChartType.BAR, KpiUnit.COUNT,
                Arrays.stream(values).mapToObj(ChartDtoTest::point).toList());
    }

    @Test
    void sinPuntosOConTodoACeroEstaVacio() {
        assertTrue(chart().isEmpty());
        assertTrue(chart(0, 0).isEmpty());
        assertFalse(chart(0, 1).isEmpty());
    }

    @Test
    void elPorcentajeSobreElTotalSumaCien() {
        ChartDto chart = chart(1, 3);

        assertEquals(25.0, chart.percentOfTotal(chart.points().get(0)), 1e-9);
        assertEquals(75.0, chart.percentOfTotal(chart.points().get(1)), 1e-9);
    }

    @Test
    void elPorcentajeSobreElMayorDaCienAlMayor() {
        ChartDto chart = chart(2, 8, 4);

        assertEquals(25.0, chart.percentOfMax(chart.points().get(0)), 1e-9);
        assertEquals(100.0, chart.percentOfMax(chart.points().get(1)), 1e-9);
        assertEquals(50.0, chart.percentOfMax(chart.points().get(2)), 1e-9);
    }

    @Test
    void conTodoACeroLosPorcentajesSonCeroYNoDividenEntreCero() {
        ChartDto chart = chart(0, 0);

        assertEquals(0.0, chart.percentOfTotal(chart.points().get(0)));
        assertEquals(0.0, chart.percentOfMax(chart.points().get(0)));
    }

    @Test
    void elTotalSumaTodosLosPuntos() {
        assertEquals(BigDecimal.valueOf(6), chart(1, 2, 3).total());
    }

    @Test
    void lasFactoriasDistinguenEtiquetasTraduciblesDeLiterales() {
        ChartPointDto estado = ChartPointDto.translated("ticket.status.OPEN", BigDecimal.ONE, "/tickets");
        ChartPointDto tipo = ChartPointDto.translated("facility.TENNIS", "TENNIS", BigDecimal.ONE, null);
        ChartPointDto instalacion = ChartPointDto.literal("Piscina", BigDecimal.ONE, "/facilities/1");

        assertEquals("ticket.status.OPEN", estado.labelKey());
        assertEquals("TENNIS", tipo.labelText());
        assertNull(instalacion.labelKey());
        assertEquals("Piscina", instalacion.labelText());
    }

    @Test
    void withToneConservaElRestoDelPunto() {
        ChartPointDto punto = ChartPointDto.literal("Piscina", BigDecimal.TEN, "/facilities/1").withTone(ChartTone.DANGER);

        assertEquals(new ChartPointDto(null, "Piscina", BigDecimal.TEN, "/facilities/1", ChartTone.DANGER, 0), punto);
    }

    @Test
    void sinColumnasEsUnGraficoDePuntos() {
        assertEquals(List.of(), chart(1, 2).columns());
        assertNull(chart(1, 2).bucket());
    }

    @Test
    void lasColumnasSeEscalanRespectoALaDeMayorTotal() {
        DateRange dia = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1));
        ChartColumnDto baja = new ChartColumnDto(dia, List.of(BigDecimal.ONE, BigDecimal.ZERO));
        ChartColumnDto alta = new ChartColumnDto(dia, List.of(BigDecimal.ONE, BigDecimal.valueOf(3)));
        ChartDto chart = ChartDto.columns(KpiUnit.COUNT, List.of(point(2), point(3)), TimeBucket.DAY, List.of(baja, alta));

        assertEquals(BigDecimal.valueOf(4), chart.maxColumnTotal());
        assertEquals(25.0, chart.percentOfMaxColumn(baja), 1e-9);
        assertEquals(100.0, chart.percentOfMaxColumn(alta), 1e-9);
    }

    @Test
    void lasBarrasDePorcentajeSeDibujanSobreCienYLasDemasSobreLaMayor() {
        ChartDto porcentajes = new ChartDto(ChartType.BAR, KpiUnit.PERCENT, List.of(point(40), point(120)));
        ChartDto cuentas = chart(2, 8);

        assertEquals(40.0, porcentajes.barPercent(porcentajes.points().get(0)), 1e-9);
        assertEquals(100.0, porcentajes.barPercent(porcentajes.points().get(1)), 1e-9);
        assertEquals(25.0, cuentas.barPercent(cuentas.points().get(0)), 1e-9);
    }

    @Test
    void conUnaEscalaComunLasBarrasSeDibujanContraElMayorDeTodas() {
        ChartDto chart = chart(2, 4);

        assertEquals(50.0, chart.barPercentOn(chart.points().get(0), BigDecimal.valueOf(4)), 1e-9);
        assertEquals(10.0, chart.barPercentOn(chart.points().get(0), BigDecimal.valueOf(20)), 1e-9);
        assertEquals(100.0, chart.barPercentOn(chart.points().get(1), null), 1e-9);
    }

    @Test
    void unPorcentajeNoCambiaDeEscala() {
        ChartDto chart = new ChartDto(ChartType.BAR, KpiUnit.PERCENT, List.of(point(40)));

        assertEquals(40.0, chart.barPercentOn(chart.points().get(0), BigDecimal.valueOf(1000)), 1e-9);
    }

    @Test
    void lasColumnasTambienSeDibujanContraLaEscalaComun() {
        DateRange dia = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1));
        ChartColumnDto columna = new ChartColumnDto(dia, List.of(BigDecimal.valueOf(5)));
        ChartDto chart = ChartDto.columns(KpiUnit.COUNT, List.of(point(5)), TimeBucket.DAY, List.of(columna));

        assertEquals(BigDecimal.valueOf(5), chart.peak());
        assertEquals(100.0, chart.percentOfColumnOn(columna, null), 1e-9);
        assertEquals(25.0, chart.percentOfColumnOn(columna, BigDecimal.valueOf(20)), 1e-9);
    }
}
