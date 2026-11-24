package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * Lo que ha pasado al cancelar una reserva.
 *
 * @param outcome      si se ha cancelado, si solo ha quedado pedida o si se ha cancelado la de todo el grupo
 * @param refunded     si se ha devuelto el uso del bono al socio; en una solicitud, si se le devolverá
 * @param blockedUntil hasta cuándo no puede cancelar el socio, si esta cancelación le ha penalizado
 */
public record BookingCancellation(Outcome outcome, boolean refunded, @Nullable LocalDateTime blockedUntil) {

    public enum Outcome {
        /** Se ha cancelado la reserva del socio. */
        CANCELLED,
        /** En grupo: sin el socio no se llega al aforo mínimo, así que su reserva sigue hasta que cancele el resto. */
        REQUESTED,
        /** En grupo: era el último que quedaba por cancelar, así que se ha cancelado la de todos. */
        GROUP_CANCELLED
    }

    public boolean isBlocked() {
        return blockedUntil != null;
    }
}
