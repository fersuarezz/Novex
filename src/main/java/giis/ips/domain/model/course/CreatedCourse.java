package giis.ips.domain.model.course;

import giis.ips.domain.model.booking.CancelledBookingDto;

import java.util.List;

/**
 * Resultado de crear un curso.
 *
 * @param cancelledBookings reservas que coincidían con sus sesiones y se han cancelado
 */
public record CreatedCourse(long id, List<CancelledBookingDto> cancelledBookings) {
}
