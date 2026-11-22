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
 * @param cancelledByClient si la canceló el propio socio
 * @param passRefunded      si al cancelarla se le devolvió el uso del bono
 * @param cancelRequestedAt cuándo pidió cancelarla, si su grupo no llegaba sin él al aforo mínimo y sigue activa
 * @param cancelRequestedBy resto de miembros del grupo que han pedido cancelarla, para que lo vean los demás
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
        int hours,
        boolean cancelledByClient,
        boolean passRefunded,
        @Nullable LocalDateTime cancelRequestedAt,
        List<String> cancelRequestedBy
) {
    public ClientBookingDto(long id, long facilityId, String facilityName, BookType usage, LocalDateTime start,
                            BookingStatus status, @Nullable LocalDateTime cancelledAt,
                            @Nullable String cancelledByCourse, @Nullable String bookedBy, List<String> groupMembers,
                            int hours, boolean cancelledByClient, boolean passRefunded,
                            @Nullable LocalDateTime cancelRequestedAt) {
        this(id, facilityId, facilityName, usage, start, status, cancelledAt, cancelledByCourse, bookedBy,
                groupMembers, hours, cancelledByClient, passRefunded, cancelRequestedAt, List.of());
    }


    public ClientBookingDto(long id, long facilityId, String facilityName, BookType usage, LocalDateTime start,
                            BookingStatus status, @Nullable LocalDateTime cancelledAt,
                            @Nullable String cancelledByCourse, @Nullable String bookedBy, List<String> groupMembers,
                            int hours) {
        this(id, facilityId, facilityName, usage, start, status, cancelledAt, cancelledByCourse, bookedBy,
                groupMembers, hours, false, cancelledByCourse != null, null);
    }

    public LocalDateTime end() {
        return new BookingSlot(start, hours).end();
    }

    public boolean isPast(LocalDateTime now) {
        return !end().isAfter(now);
    }

    public boolean isOngoing(LocalDateTime now) {
        return !start.isAfter(now) && end().isAfter(now);
    }

    public boolean isCancelRequested() {
        return status == BookingStatus.ACTIVE && cancelRequestedAt != null;
    }

    /**
     * Si el socio aún puede cancelarla: activa, sin solicitud pendiente y con al menos 1 hora de antelación.
     */
    public boolean canBeCancelled(LocalDateTime now) {
        return status == BookingStatus.ACTIVE && cancelRequestedAt == null && CancellationPolicy.canCancel(start, now);
    }

    /**
     * Si al cancelarla ahora se devolvería el uso del bono.
     */
    public boolean refundsIfCancelled(LocalDateTime now) {
        return CancellationPolicy.refunds(start, now);
    }

    public LocalDateTime cancelDeadline() {
        return CancellationPolicy.deadline(start);
    }

    public LocalDateTime refundDeadline() {
        return CancellationPolicy.refundDeadline(start);
    }
}
