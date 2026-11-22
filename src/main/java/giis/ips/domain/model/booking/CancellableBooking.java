package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * Lo que hace falta de una reserva para cancelarla.
 *
 * @param clientId          socio dueño del bono que gasta
 * @param bookedBy          socio que hizo la reserva; en grupo es el mismo para todos los miembros
 * @param cancelRequestedAt cuándo pidió cancelarla el socio, si su grupo no llegaba sin él al aforo mínimo
 */
public record CancellableBooking(long id, long clientId, long facilityId, LocalDateTime start, int hours,
                                 BookingStatus status, @Nullable Long bookedBy,
                                 @Nullable LocalDateTime cancelRequestedAt) {

    public boolean isCancelRequested() {
        return cancelRequestedAt != null;
    }
}
