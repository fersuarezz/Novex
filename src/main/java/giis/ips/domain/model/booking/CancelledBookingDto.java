package giis.ips.domain.model.booking;

import java.time.LocalDateTime;

/**
 * Reserva que se ha cancelado al crear un curso, para avisar al administrador que lo crea.
 */
public record CancelledBookingDto(String clientName, String facilityName, LocalDateTime start, int hours) {

    public CancelledBookingDto(String clientName, String facilityName, LocalDateTime start) {
        this(clientName, facilityName, start, BookingSlot.MIN_HOURS);
    }

    public LocalDateTime end() {
        return new BookingSlot(start, hours).end();
    }
}
