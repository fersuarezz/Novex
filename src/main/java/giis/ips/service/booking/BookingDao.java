package giis.ips.service.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingSlot;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.booking.CancellableBooking;
import giis.ips.domain.model.booking.CancellationReason;
import giis.ips.domain.model.booking.ClientBookingDto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface BookingDao {
    /**
     * Bloquea la instalación hasta el fin de la transacción para que las reservas y los cursos de una misma
     * instalación se atiendan de uno en uno.
     */
    void lockFacility(long facilityId);

    /**
     * Reservas activas de la instalación que empiezan en {@code [from, to)}, ordenadas por hora. Para encontrar las
     * que siguen en curso a una hora, {@code from} debe retrasarse {@link BookingSlot#MAX_DURATION}.
     */
    List<ActiveBooking> findActiveByFacilityBetween(long facilityId, LocalDateTime from, LocalDateTime to);

    /**
     * Reservas activas del cliente en instalaciones de ese tipo que empiezan en {@code (from, to)}.
     */
    List<ActiveBooking> findActiveOfClientByTypeStrictlyBetween(long clientId, String facilityType,
                                                                LocalDateTime from, LocalDateTime to);

    /**
     * El bono más antiguo del cliente para ese tipo de instalación al que le queda algún uso.
     */
    Optional<Long> findOldestPassIdWithUses(long clientId, String facilityType);

    /**
     * Usos que le quedan al cliente por tipo de instalación, sumando todos sus bonos. Los tipos sin usos no
     * aparecen.
     */
    Map<String, Integer> countUnusedPasses(long clientId);

    /**
     * Crea una reserva activa de {@code hours} horas que gasta un uso del bono.
     *
     * @return identificador de la reserva
     */
    long insert(long passId, long facilityId, LocalDateTime start, int hours, long bookedBy);

    /**
     * Cancela las reservas por el curso indicado y devuelve a cada bono el uso que gastó.
     */
    void cancelByCourse(Collection<Long> bookingIds, long courseId);

    /**
     * Cancela las reservas por un motivo del club distinto de un curso (reparación, alquiler a terceros) y
     * compensa a cada bono: devuelve el uso que gastó y suma un uso extra.
     */
    void cancelByClub(Collection<Long> bookingIds, CancellationReason reason);

    /**
     * Cancela las reservas por el alquiler de la instalación a una empresa y compensa a cada socio: devuelve el uso del
     * bono y suma un uso extra. La empresa paga un uso por reserva a precio de uso individual.
     */
    void cancelByRental(Collection<Long> bookingIds, long rentalId);

    /**
     * Cancela las reservas activas de la instalación que coinciden en algún momento con {@code [from, to)},
     * incluidas las que ya están en curso, y compensa a cada bono: devuelve el uso que
     * gastó y suma un uso extra.
     *
     * @return reservas canceladas
     */
    int cancelForRepair(long facilityId, LocalDateTime from, LocalDateTime to);

    int countForRepair(long facilityId, LocalDateTime from, LocalDateTime to);

    /**
     * Reservas del cliente, activas y canceladas, de la más reciente a la más antigua.
     */
    List<ClientBookingDto> findByClient(long clientId);

    /**
     * Reservas activas de cualquier cliente en ese día, ordenadas por hora.
     */
    List<BookingSlotDto> getBookingsOn(LocalDate day);

    /**
     * La reserva, activa o cancelada, con lo que hace falta para cancelarla.
     */
    Optional<CancellableBooking> findCancellable(long bookingId);

    /**
     * Reservas activas del grupo: misma instalación, misma hora de inicio y mismo socio que reservó. Incluye las
     * que tienen la cancelación pedida.
     */
    List<CancellableBooking> findActiveGroup(long facilityId, LocalDateTime start, Long bookedBy);

    /**
     * Cancela la reserva a petición del socio y, si {@code refund}, devuelve el uso al bono que gastó.
     */
    void cancelByClient(long bookingId, LocalDateTime cancelledAt, boolean refund);

    /**
     * Apunta que el socio quiere cancelar la reserva; sigue activa hasta que cancele el resto del grupo.
     */
    void requestCancel(long bookingId, LocalDateTime requestedAt);

    /**
     * Cancelaciones del socio desde {@code since} (incluido): las que canceló él y las que pidió cancelar en grupo,
     * contadas desde que lo pidió, aunque sigan pendientes. Las canceladas por un curso no cuentan.
     */
    int countCancelledByClientSince(long clientId, LocalDateTime since);

    /**
     * Hasta cuándo se le prohibió cancelar al socio la última vez que se le penalizó, aunque ya haya pasado.
     */
    Optional<LocalDateTime> findBlockedUntil(long clientId);

    /**
     * Prohíbe cancelar al socio hasta ese momento.
     */
    void blockUntil(long clientId, LocalDateTime until);
}
