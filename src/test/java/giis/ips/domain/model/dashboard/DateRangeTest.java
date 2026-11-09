package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DateRangeTest {

    @Test
    void unRangoDeUnSoloDiaEsValido() {
        LocalDate dia = LocalDate.of(2026, 10, 26);

        assertDoesNotThrow(() -> new DateRange(dia, dia));
    }

    @Test
    void elInicioNoPuedeSerPosteriorAlFin() {
        assertThrows(IllegalArgumentException.class,
                () -> new DateRange(LocalDate.of(2026, 10, 27), LocalDate.of(2026, 10, 26)));
    }

    @Test
    void fromDateTimeEsElComienzoDelPrimerDia() {
        DateRange rango = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        assertEquals(LocalDateTime.of(2026, 10, 1, 0, 0), rango.fromDateTime());
    }

    @Test
    void toExclusiveDateTimeEsElComienzoDelDiaSiguienteAlUltimo() {
        DateRange rango = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        assertEquals(LocalDateTime.of(2026, 11, 1, 0, 0), rango.toExclusiveDateTime());
    }

    @Test
    void unInstanteDelUltimoDiaQuedaDentroDelRangoDeTimestamps() {
        DateRange rango = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        LocalDateTime cierre = LocalDateTime.of(2026, 10, 31, 10, 0);

        assertTrue(!cierre.isBefore(rango.fromDateTime()) && cierre.isBefore(rango.toExclusiveDateTime()));
    }

    @Test
    void toExclusiveDateTimeCruzaElFinDeAnio() {
        DateRange rango = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));

        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), rango.toExclusiveDateTime());
    }

    @Test
    void hastaUnMesSeVePorDiasYMasLargoPorMeses() {
        assertEquals(TimeBucket.DAY, new DateRange(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 14)).bucket());
        assertEquals(TimeBucket.DAY, new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)).bucket());
        assertEquals(TimeBucket.MONTH, new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1)).bucket());
    }

    @Test
    void porDiasHayUnTramoPorCadaDia() {
        DateRange rango = new DateRange(LocalDate.of(2026, 10, 30), LocalDate.of(2026, 11, 1));

        assertEquals(3, rango.days());
        assertEquals(List.of(LocalDate.of(2026, 10, 30), LocalDate.of(2026, 10, 31), LocalDate.of(2026, 11, 1)),
                rango.split().stream().peek(dia -> assertEquals(dia.from(), dia.to())).map(DateRange::from).toList());
    }

    @Test
    void porMesesElUltimoSeRecortaAlFinDelRango() {
        DateRange anioHastaHoy = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 10));

        assertEquals(List.of(
                        new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)),
                        new DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 10))),
                anioHastaHoy.split());
    }

    @Test
    void containsIncluyeAmbosExtremos() {
        DateRange rango = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        assertTrue(rango.contains(LocalDate.of(2026, 10, 1)));
        assertTrue(rango.contains(LocalDate.of(2026, 10, 31)));
        assertFalse(rango.contains(LocalDate.of(2026, 11, 1)));
    }
}
