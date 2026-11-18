package giis.ips.service.booking;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.course.CourseSchedule;
import jakarta.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface BookingService {

    /**
     * Reserva una franja de una o dos horas de una instalación que se pueda reservar, como mucho 72 horas después
     * de ahora. En las de uso individual caben a la vez tantas reservas como aforo tenga; en las de uso colectivo el
     * grupo, de entre el aforo mínimo y el aforo, la usa en exclusiva. Cada miembro gasta un uso de un bono suyo del
     * tipo de la instalación y ninguno puede pasar de 2 horas de ese tipo de instalación en ningún periodo de 24 horas.
     * Si algún miembro no cumple, nadie reserva y se lanza {@link giis.ips.domain.exception.BookingMembersException}
     * con los fallos de todos.
     *
     * @return identificador de la reserva del socio que reserva
     */
    long book(long clientId, NewBookingDto booking) throws ApplicationException;

    /**
     * Horas del día a las que empieza una franja libre de {@code hours} horas: sin curso, dentro del plazo de
     * 72 horas y, en todas sus horas, con plazas libres (individual) o sin otra reserva (colectiva).
     */
    List<AvailableSlotDto> availableSlots(long facilityId, LocalDate date, int hours) throws ApplicationException;

    /**
     * Todo lo que necesita el formulario de reserva: las instalaciones que se pueden reservar, los días del plazo
     * de 72 horas y, si se ha elegido una instalación, sus horas libres. Lo elegido que no sea válido se sustituye
     * por el valor por defecto (sin instalación, hoy, 1 hora).
     */
    BookingFormData formData(long clientId, @Nullable Long facilityId, @Nullable LocalDate date,
                             @Nullable Integer hours);

    /**
     * Socio activo con ese DNI con el que se puede compartir una reserva.
     */
    PartnerDto findPartner(long clientId, String nif) throws ApplicationException;

    /**
     * Los socios con esos DNI, en el mismo orden y sin repetir; los DNI se normalizan (sin espacios, en mayúsculas).
     * Los de quienes ya no son socios activos se devuelven como {@link PartnerDto#unknown(String)}.
     */
    List<PartnerDto> findPartners(@Nullable List<String> nifs);

    /**
     * Añade al grupo el socio activo con ese DNI, si no estaba ya.
     *
     * @return DNI del grupo, normalizados, con el nuevo al final
     * @throws ApplicationException si el DNI está vacío, no es de un socio activo o es el del propio socio
     */
    List<String> addPartner(long clientId, @Nullable List<String> partnerNifs, String nif) throws ApplicationException;

    /**
     * Quita del grupo el socio con ese DNI.
     *
     * @return DNI que quedan en el grupo, normalizados
     */
    List<String> removePartner(@Nullable List<String> partnerNifs, String nif);

    /**
     * Reservas del socio que aún no han terminado, de la más cercana a la más lejana. Incluye las que ha cancelado
     * un curso, para que el socio vea el aviso; las ya pasadas no se muestran.
     */
    List<ClientBookingDto> listMine(long clientId);

    /**
     * El curso tiene prioridad: cancela las reservas futuras de la instalación que coinciden con alguna de sus
     * sesiones y devuelve los usos de los bonos. El socio lo ve en sus reservas como cancelada por el curso.
     *
     * @return reservas canceladas, para avisar a quien crea el curso
     */
    List<CancelledBookingDto> cancelForCourse(long courseId, long facilityId, CourseSchedule schedule);

    /**
     * Cancela las reservas de la instalación que coinciden con {@code [from, to)}, incluidas las que ya están en
     * curso, porque se abre una orden de reparación. De momento no se devuelve el uso de los bonos.
     *
     * @return cuántas reservas se han cancelado
     */
    int cancelBookingsForRepair(long facilityId, LocalDateTime from, LocalDateTime to);
}
