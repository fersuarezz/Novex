package giis.ips.domain.model.absence;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbsencePeriodTest {

    private static final AbsencePeriod PERIODO_2026 =
            new AbsencePeriod(LocalDate.of(2026, 2, 1), LocalDate.of(2027, 1, 31));

    @Test
    void elPeriodoVaDelUnoDeFebreroAlTreintaYUnoDeEnero() {
        assertEquals(PERIODO_2026, AbsencePeriod.containing(LocalDate.of(2026, 10, 16)));
    }

    @Test
    void eneroPerteneceAlPeriodoQueEmpezoElAnioAnterior() {
        assertEquals(PERIODO_2026, AbsencePeriod.containing(LocalDate.of(2027, 1, 15)));
        assertEquals(PERIODO_2026, AbsencePeriod.containing(LocalDate.of(2027, 1, 31)));
    }

    @Test
    void elUnoDeFebreroEmpiezaUnPeriodoNuevo() {
        assertEquals(PERIODO_2026, AbsencePeriod.containing(LocalDate.of(2026, 2, 1)));
        assertEquals(new AbsencePeriod(LocalDate.of(2027, 2, 1), LocalDate.of(2028, 1, 31)),
                AbsencePeriod.containing(LocalDate.of(2027, 2, 1)));
    }

    @Test
    void containsIncluyeElPrimerYElUltimoDia() {
        assertTrue(PERIODO_2026.contains(LocalDate.of(2026, 2, 1)));
        assertTrue(PERIODO_2026.contains(LocalDate.of(2027, 1, 31)));
        assertFalse(PERIODO_2026.contains(LocalDate.of(2026, 1, 31)));
        assertFalse(PERIODO_2026.contains(LocalDate.of(2027, 2, 1)));
    }
}
