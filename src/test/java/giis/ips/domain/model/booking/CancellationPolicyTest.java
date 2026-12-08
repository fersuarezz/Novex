package giis.ips.domain.model.booking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CancellationPolicyTest {

    private static final LocalDateTime RESERVA = LocalDateTime.of(2026, 12, 10, 18, 0);
    private static final Duration DIA = Duration.ofDays(1);

    static Stream<Object[]> configuracionesInvalidas() {
        Duration h = Duration.ofHours(1);
        return Stream.of(
                new Object[]{h.negated(), h, 3, DIA, DIA, 1},
                new Object[]{h, h.negated(), 3, DIA, DIA, 1},
                new Object[]{h, h, 0, DIA, DIA, 1},
                new Object[]{h, h, 3, Duration.ZERO, DIA, 1},
                new Object[]{h, h, 3, DIA, DIA.negated(), 1},
                new Object[]{h, h, 3, DIA, DIA, 0});
    }

    @ParameterizedTest
    @MethodSource("configuracionesInvalidas")
    void unaConfiguracionIncoherenteSeRechaza(Duration min, Duration refund, int cancelaciones, Duration ventana,
                                              Duration duracion, int extra) {
        assertThrows(IllegalArgumentException.class,
                () -> new CancellationPolicy(min, refund, cancelaciones, ventana, duracion, extra));
    }

    @Test
    void lasAntelacionesSeMidenDesdeElInicioDeLaReserva() {
        CancellationPolicy politica = CancellationPolicy.DEFAULT;

        assertEquals(RESERVA.minusHours(1), politica.deadline(RESERVA));
        assertEquals(RESERVA.minusHours(12), politica.refundDeadline(RESERVA));
        assertEquals(2, politica.clubReturnedUses());
        assertTrue(politica.canCancel(RESERVA, RESERVA.minusHours(1)));
        assertFalse(politica.canCancel(RESERVA, RESERVA.minusMinutes(59)));
        assertTrue(politica.refunds(RESERVA, RESERVA.minusHours(12)));
        assertFalse(politica.refunds(RESERVA, RESERVA.minusHours(11)));
    }
}
