package giis.ips.service.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingSlot;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.facility.FacilityOccupancySource;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Las reservas activas de la instalación: una franja por hora reservada. En las de uso individual junta las de
 * todos los socios de esa hora ("2 reservas individuales") y dice cuántas plazas quedan; en las de uso colectivo es
 * la del grupo ("Grupo de 4"). Solo el administrador ve quién ha reservado: los nombres de pila en la franja y los
 * completos al pasar el ratón.
 */
@Component
@RequiredArgsConstructor
public class BookingOccupancySource implements FacilityOccupancySource {

    /** Nombres que caben en la franja; del resto solo se dice cuántos son. */
    static final int NAMES_SHOWN = 2;

    private final BookingDao bookingDao;
    private final FacilityDao facilityDao;
    private final MessageSource messageSource;

    @Override
    public List<TimelineSlot> slots(long facilityId, LocalDate from, LocalDate to, boolean forAdmin) {
        FacilityDto facility = facilityDao.getById(facilityId).orElse(null);
        if (facility == null)
            return List.of();

        // Una franja por hora de inicio y duración: las de 1 y 2 horas que empiezan a la vez son franjas distintas
        Map<BookingSlot, List<String>> bySlot = bookingDao.findActiveByFacilityBetween(facilityId,
                        from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream()
                .collect(Collectors.groupingBy(ActiveBooking::slot,
                        () -> new TreeMap<>(Comparator.comparing(BookingSlot::start).thenComparingInt(BookingSlot::hours)),
                        Collectors.mapping(ActiveBooking::clientName, Collectors.toList())));

        Locale locale = LocaleContextHolder.getLocale();
        boolean group = facility.type().bookType() == BookType.COLLECTIVE;
        return bySlot.entrySet().stream()
                .map(entry -> toSlot(facility, group, entry.getKey(), entry.getValue(), forAdmin, locale))
                .toList();
    }

    private TimelineSlot toSlot(FacilityDto facility, boolean group, BookingSlot slot, List<String> names,
                                boolean forAdmin, Locale locale) {
        int people = names.size();
        String title = message(group ? "booking.timeline.group" : "booking.timeline.individual", locale, people);
        String summary = group
                ? message("booking.timeline.groupSummary", locale, people)
                : message("booking.timeline.occupied", locale, people, facility.capacity());

        // Línea bajo la hora: el administrador ve quién; el socio, las plazas que quedan (en grupo ya va en el título)
        String occupancy;
        if (forAdmin)
            occupancy = shortNames(names, locale);
        else
            occupancy = group ? "" : message("booking.timeline.free", locale, Math.max(0, facility.capacity() - people));
        String tooltip = forAdmin ? summary + ": " + String.join(", ", names) : summary;

        return new TimelineSlot(SlotKind.BOOKING, title, null, slot.start().toLocalDate(), slot.start().toLocalTime(),
                slot.end().toLocalTime(), people, occupancy, tooltip);
    }

    /**
     * Nombres de pila de los primeros socios y cuántos más hay, p. ej. "Iván, Hugo y 2 más".
     */
    private String shortNames(List<String> names, Locale locale) {
        String shown = names.stream()
                .limit(NAMES_SHOWN)
                .map(name -> name.strip().split("\\s+")[0])
                .collect(Collectors.joining(", "));
        int rest = names.size() - NAMES_SHOWN;
        return rest > 0 ? message("booking.timeline.more", locale, shown, rest) : shown;
    }

    private String message(String code, Locale locale, Object... args) {
        return messageSource.getMessage(code, args, locale);
    }
}
