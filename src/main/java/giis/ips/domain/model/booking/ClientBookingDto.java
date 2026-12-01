package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Una reserva del socio, para su panel de reservas.
 *
 * @param bookedBy          quién hizo la reserva, si fue otro miembro del grupo
 * @param groupMembers      resto de miembros del grupo; vacío en las individuales
 * @param clubReason        motivo por el que la canceló el club, o null si no fue el club
 * @param cancelledByCourse curso que provocó la cancelación, si se canceló por uno
 * @param hours             horas que dura (1 o 2)
 * @param cancelledByClient si la canceló el propio socio
 * @param passRefunded      si al cancelarla se le devolvió el uso del bono
 * @param cancelRequestedAt cuándo pidió cancelarla, si su grupo no llegaba sin él al aforo mínimo y sigue activa
 * @param cancelRequestedBy resto de miembros del grupo que han pedido cancelarla, para que lo vean los demás
 * @param groupMinCapacity  aforo mínimo de la instalación, para saber qué pasará si cancela en grupo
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
        List<String> cancelRequestedBy,
        int groupMinCapacity,
        @Nullable CancellationReason clubReason
) {
    public ClientBookingDto(long id, long facilityId, String facilityName, BookType usage, LocalDateTime start,
                            BookingStatus status, @Nullable LocalDateTime cancelledAt,
                            @Nullable String cancelledByCourse, @Nullable String bookedBy, List<String> groupMembers,
                            int hours, boolean cancelledByClient, boolean passRefunded,
                            @Nullable LocalDateTime cancelRequestedAt) {
        this(id, facilityId, facilityName, usage, start, status, cancelledAt, cancelledByCourse, bookedBy,
                groupMembers, hours, cancelledByClient, passRefunded, cancelRequestedAt, List.of(),
                FacilityDto.DEFAULT_MIN_CAPACITY, cancelledByCourse == null ? null : CancellationReason.COURSE);
    }

    public ClientBookingDto(long id, long facilityId, String facilityName, BookType usage, LocalDateTime start,
                            BookingStatus status, @Nullable LocalDateTime cancelledAt,
                            @Nullable String cancelledByCourse, @Nullable String bookedBy, List<String> groupMembers,
                            int hours, boolean cancelledByClient, boolean passRefunded,
                            @Nullable LocalDateTime cancelRequestedAt, List<String> cancelRequestedBy,
                            int groupMinCapacity) {
        this(id, facilityId, facilityName, usage, start, status, cancelledAt, cancelledByCourse, bookedBy,
                groupMembers, hours, cancelledByClient, passRefunded, cancelRequestedAt, cancelRequestedBy,
                groupMinCapacity, cancelledByCourse == null ? null : CancellationReason.COURSE);
    }

    /**
     * Si se canceló porque se alquiló la instalación a una empresa ese día.
     */
    public boolean cancelledByRental() {
        return clubReason == CancellationReason.THIRD_PARTY_RENTAL;
    }

    /**
     * Miembros del grupo que seguirían si cancelase: el resto menos los que ya han pedido cancelar.
     */
    private int stayingIfCancelled() {
        return groupMembers.size() - cancelRequestedBy.size();
    }

    /**
     * Si al cancelar solo quedaría pedida: sin él el resto no llega al aforo mínimo.
     */
    public boolean cancelWouldBeRequest() {
        int staying = stayingIfCancelled();
        return usage == BookType.COLLECTIVE && staying > 0 && staying < groupMinCapacity;
    }

    /**
     * Si al cancelar se cancelaría la de todo el grupo: es el último que no la ha pedido.
     */
    public boolean cancelWouldCancelGroup() {
        return usage == BookType.COLLECTIVE && !groupMembers.isEmpty() && stayingIfCancelled() == 0;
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
     * Si el socio aún puede cancelarla: activa, sin solicitud pendiente y con la antelación mínima de la política.
     */
    public boolean canBeCancelled(LocalDateTime now, CancellationPolicy policy) {
        return status == BookingStatus.ACTIVE && cancelRequestedAt == null && policy.canCancel(start, now);
    }

    /**
     * Si al cancelarla ahora se devolvería el uso del bono.
     */
    public boolean refundsIfCancelled(LocalDateTime now, CancellationPolicy policy) {
        return policy.refunds(start, now);
    }

    public LocalDateTime cancelDeadline(CancellationPolicy policy) {
        return policy.deadline(start);
    }

    public LocalDateTime refundDeadline(CancellationPolicy policy) {
        return policy.refundDeadline(start);
    }
}
