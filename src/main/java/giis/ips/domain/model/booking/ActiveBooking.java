package giis.ips.domain.model.booking;

import java.time.LocalDateTime;

/**
 * Reserva activa de una instalación, con el socio dueño del bono que gasta.
 */
public record ActiveBooking(long id, long clientId, String clientName, long facilityId, LocalDateTime start) {

    public BookingSlot slot() {
        return new BookingSlot(start);
    }
}
