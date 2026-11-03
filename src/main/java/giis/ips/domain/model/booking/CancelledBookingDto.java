package giis.ips.domain.model.booking;

import java.time.LocalDateTime;

/**
 * Reserva que se ha cancelado al crear un curso, para avisar al administrador que lo crea.
 */
public record CancelledBookingDto(String clientName, String facilityName, LocalDateTime start) {

    public LocalDateTime end() {
        return new BookingSlot(start).end();
    }
}
