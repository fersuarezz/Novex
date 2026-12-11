package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.BookType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientBookingDtoStateTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 10, 18, 0);
    private static final CancellationPolicy POLITICA = CancellationPolicy.DEFAULT;

    private static ClientBookingDto reserva(BookingStatus estado, LocalDateTime pedidaCancelar, String curso) {
        return new ClientBookingDto(1, 5, "Pista", BookType.INDIVIDUAL, INICIO, estado, null, curso, null,
                List.of(), 2, false, false, pedidaCancelar);
    }

    @Test
    void duraDesdeElInicioYSeSituaEnElTiempo() {
        ClientBookingDto r = reserva(BookingStatus.ACTIVE, null, null);

        assertEquals(INICIO.plusHours(2), r.end());
        assertFalse(r.isPast(INICIO.plusHours(1)));
        assertTrue(r.isPast(INICIO.plusHours(2)));
        assertTrue(r.isOngoing(INICIO));
        assertFalse(r.isOngoing(INICIO.minusMinutes(1)));
        assertFalse(r.isOngoing(INICIO.plusHours(2)));
    }

    @Test
    void soloSePuedeCancelarActivaSinSolicitudYConAntelacion() {
        LocalDateTime pronto = INICIO.minusDays(1);

        assertTrue(reserva(BookingStatus.ACTIVE, null, null).canBeCancelled(pronto, POLITICA));
        assertFalse(reserva(BookingStatus.ACTIVE, null, null).canBeCancelled(INICIO.minusMinutes(30), POLITICA));
        assertFalse(reserva(BookingStatus.ACTIVE, pronto, null).canBeCancelled(pronto, POLITICA));
        assertFalse(reserva(BookingStatus.CANCELLED, null, null).canBeCancelled(pronto, POLITICA));
        assertTrue(reserva(BookingStatus.ACTIVE, pronto, null).isCancelRequested());
        assertFalse(reserva(BookingStatus.CANCELLED, pronto, null).isCancelRequested());
        assertFalse(reserva(BookingStatus.ACTIVE, null, null).isCancelRequested());
    }

    @Test
    void lasFechasLimiteYElMotivoSalenDeLaPoliticaYElCurso() {
        ClientBookingDto porCurso = reserva(BookingStatus.CANCELLED, null, "Yoga");

        assertEquals(INICIO.minusHours(1), porCurso.cancelDeadline(POLITICA));
        assertEquals(INICIO.minusHours(12), porCurso.refundDeadline(POLITICA));
        assertTrue(porCurso.refundsIfCancelled(INICIO.minusDays(1), POLITICA));
        assertFalse(porCurso.refundsIfCancelled(INICIO.minusHours(2), POLITICA));
        assertEquals(CancellationReason.COURSE, porCurso.clubReason());
        assertFalse(porCurso.cancelledByRental());
    }
}
