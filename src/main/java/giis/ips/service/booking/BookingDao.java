package giis.ips.service.booking;

import giis.ips.domain.model.booking.BookingSlotDto;

import java.time.LocalDate;
import java.util.List;

public interface BookingDao {
    /** Reservas de cualquier cliente en ese día, más todas las del cliente indicado (de cualquier fecha). */
    List<BookingSlotDto> getBookingsOnOrOf(LocalDate day, long clientId);
}
