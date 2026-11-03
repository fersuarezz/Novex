package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.TypeUsage;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Una reserva del socio, para su panel de reservas.
 *
 * @param bookedBy          quién hizo la reserva, si fue otro miembro del grupo
 * @param groupMembers      resto de miembros del grupo; vacío en las individuales
 * @param cancelledByCourse curso que provocó la cancelación, si se canceló por uno
 */
public record ClientBookingDto(
        long id,
        long facilityId,
        String facilityName,
        TypeUsage usage,
        LocalDateTime start,
        BookingStatus status,
        @Nullable LocalDateTime cancelledAt,
        @Nullable String cancelledByCourse,
        @Nullable String bookedBy,
        List<String> groupMembers
) {

    public LocalDateTime end() {
        return new BookingSlot(start).end();
    }

    public boolean isPast(LocalDateTime now) {
        return !end().isAfter(now);
    }

    public boolean isOngoing(LocalDateTime now) {
        return !start.isAfter(now) && end().isAfter(now);
    }
}
