package giis.ips.service.booking;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.course.CourseSchedule;

import java.time.LocalDate;
import java.util.List;

public interface BookingService {

    /**
     * Reserva una franja de una hora de la instalación. En las de uso individual caben a la vez tantas reservas como
     * aforo tenga; en las de uso colectivo el grupo, de entre el aforo mínimo y el aforo, la usa en exclusiva. Cada miembro gasta un bono suyo del
     * tipo de la instalación y ninguno puede tener otra reserva de la misma instalación a menos de 24 horas.
     * Si algún miembro no cumple, nadie reserva y se lanza {@link giis.ips.domain.exception.BookingMembersException}
     * con los fallos de todos.
     *
     * @return identificador de la reserva del socio que reserva
     */
    long book(long clientId, NewBookingDto booking) throws ApplicationException;

    /**
     * Horas del día a las que todavía se puede reservar la instalación: sin curso y, en las de uso individual, con
     * plazas libres; en las de uso colectivo, sin otra reserva.
     */
    List<AvailableSlotDto> availableSlots(long facilityId, LocalDate date) throws ApplicationException;

    BookingFormData formData(long clientId);

    /**
     * Socio activo con ese DNI con el que se puede compartir una reserva.
     */
    PartnerDto findPartner(long clientId, String nif) throws ApplicationException;

    /**
     * Los socios con esos DNI, en el mismo orden. Los DNI de los que ya no son socios activos se devuelven como
     * {@link PartnerDto#unknown(String)}.
     */
    List<PartnerDto> findPartners(List<String> nifs);

    /**
     * Reservas del socio, de la más reciente a la más antigua, incluidas las canceladas.
     */
    List<ClientBookingDto> listMine(long clientId);

    /**
     * El curso tiene prioridad: cancela las reservas futuras de la instalación que coinciden con alguna de sus
     * sesiones y devuelve los bonos. El socio lo ve en sus reservas como cancelada por el curso.
     *
     * @return reservas canceladas, para avisar a quien crea el curso
     */
    List<CancelledBookingDto> cancelForCourse(long courseId, long facilityId, CourseSchedule schedule);
}
