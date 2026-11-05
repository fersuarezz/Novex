package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.BookType;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Una reserva del socio, para su panel de reservas.
 *
 * @param bookedBy          quién hizo la reserva, si fue otro miembro del grupo
 * @param groupMembers      resto de miembros del grupo; vacío en las individuales
 * @param cancelledByCourse curso que provocó la cancelación, si se canceló por uno
 * @param hours             horas que dura (1 o 2)
 */
public record ClientBookingDto(
        long id,
        long facilityId,
        String facilityName,
        BookType usage,
        LocalDateTime start,
        BookingStatus status,
        @Nullable LocalDateTime cancelledAt,
        @Nullable String cancelledByCourse,
        @Nullable String bookedBy,
        List<String> groupMembers,
        int hours
) {

    public LocalDateTime end() {
        return new BookingSlot(start, hours).end();
    }

    public boolean isPast(LocalDateTime now) {
        return !end().isAfter(now);
    }

    public boolean isOngoing(LocalDateTime now) {
        return !start.isAfter(now) && end().isAfter(now);
    }
}
