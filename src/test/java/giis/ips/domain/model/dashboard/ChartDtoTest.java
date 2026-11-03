package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;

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

        assertEquals(new ChartPointDto(null, "Piscina", BigDecimal.TEN, "/facilities/1", ChartTone.DANGER), punto);
    }
}
