package giis.ips.service.booking;

import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingSlot;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.facility.FacilityOccupancySource;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Las reservas activas de la instalación: una franja por reserva, con las personas que la ocupan. En las de uso
 * colectivo la franja es la del grupo. Solo el administrador ve quién ha reservado.
 */
@Component
@RequiredArgsConstructor
public class BookingOccupancySource implements FacilityOccupancySource {

    private final BookingDao bookingDao;
    private final FacilityDao facilityDao;
    private final MessageSource messageSource;

    @Override
    public List<TimelineSlot> slots(long facilityId, LocalDate from, LocalDate to, boolean forAdmin) {
        FacilityDto facility = facilityDao.getById(facilityId).orElse(null);
        if (facility == null)
            return List.of();

        Map<LocalDateTime, List<String>> byStart = bookingDao.findActiveByFacilityBetween(facilityId,
                        from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream()
                .collect(Collectors.groupingBy(ActiveBooking::start, TreeMap::new,
                        Collectors.mapping(ActiveBooking::clientName, Collectors.toList())));

        boolean group = facility.type().typeUsage() == TypeUsage.COLLECTIVE;
        String title = messageSource.getMessage(group ? "booking.timeline.group" : "booking.timeline.individual",
                null, LocaleContextHolder.getLocale());
        return byStart.entrySet().stream()
                .map(entry -> new TimelineSlot(SlotKind.BOOKING, title,
                        forAdmin ? String.join(", ", entry.getValue()) : null, entry.getKey().toLocalDate(),
                        entry.getKey().toLocalTime(), entry.getKey().plus(BookingSlot.DURATION).toLocalTime(),
                        entry.getValue().size()))
                .toList();
    }
}
