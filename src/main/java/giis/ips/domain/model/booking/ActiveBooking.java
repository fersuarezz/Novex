package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * Reserva activa de una instalación, con el socio dueño del bono que gasta.
 *
 * @param hours        horas que dura
 * @param facilityName nombre de la instalación, para los avisos que hablan de otra reserva del socio
 */
public record ActiveBooking(long id, long clientId, String clientName, long facilityId, LocalDateTime start,
                            int hours, @Nullable String facilityName) {

    /**
     * Reserva de una hora, sin el nombre de la instalación.
     */
    public ActiveBooking(long id, long clientId, String clientName, long facilityId, LocalDateTime start) {
        this(id, clientId, clientName, facilityId, start, BookingSlot.MIN_HOURS, null);
    }

    public BookingSlot slot() {
        return new BookingSlot(start, hours);
    }
}
