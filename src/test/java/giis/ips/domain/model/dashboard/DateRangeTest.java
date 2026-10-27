package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
