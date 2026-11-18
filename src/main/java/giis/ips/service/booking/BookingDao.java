package giis.ips.service.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingSlot;
import giis.ips.domain.model.booking.BookingSlotDto;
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
     * Cancela las reservas activas de la instalación que coinciden en algún momento con {@code [from, to)},
     * incluidas las que ya están en curso. De momento no se devuelve el uso a los bonos.
     *
     * @return reservas canceladas
     */
    int cancelForRepair(long facilityId, LocalDateTime from, LocalDateTime to);

    /**
     * Reservas del cliente, activas y canceladas, de la más reciente a la más antigua.
     */
    List<ClientBookingDto> findByClient(long clientId);

    /**
     * Reservas activas de cualquier cliente en ese día, ordenadas por hora.
     */
    List<BookingSlotDto> getBookingsOn(LocalDate day);
}
