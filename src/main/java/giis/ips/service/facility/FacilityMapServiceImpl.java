package giis.ips.service.facility;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.event.EventDto;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.event.EventDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FacilityMapServiceImpl implements FacilityMapService {

    private final static Logger logger = LoggerFactory.getLogger(FacilityMapServiceImpl.class);

    // TODO: en un futuro se tendrá la duración de las reservas de las instalaciones
    static final Duration BOOKING_DURATION = Duration.ofMinutes(60);

    private final FacilityDao facilityDao;
    private final EventDao eventDao;
    private final BookingDao bookingDao;
    private final ClubHours clubHours;

    private final Clock clock;

    @Override
    public List<FacilityMapItemDto> getMap(long userId, String type, FacilityStatus status, boolean onlyReserved) {
        logger.info("Fetching facility map for user {} with type filter {}, status filter {} and onlyReserved {}",
                userId, type, status, onlyReserved);
        LocalDateTime now = LocalDateTime.now(clock);

        Map<Long, List<EventDto>> coursesByFacility = eventDao.getCoursesOn(now.toLocalDate()).stream()
                .collect(Collectors.groupingBy(EventDto::facilityId));


        List<BookingSlotDto> bookings = bookingDao.getBookingsOnOrOf(now.toLocalDate(), userId);

        // Instalaciones reservadas por el usuario
        Set<Long> myReservations = bookings.stream()
                .filter(b -> b.clientId() == userId)
                .map(BookingSlotDto::facilityId)
                .collect(Collectors.toSet());

        // Instalaciones reservadas por otro socio en este instante
        Set<Long> reservedByOthersNow = bookings.stream()
                .filter(b -> b.clientId() != userId && isActiveAt(b, now))
                .map(BookingSlotDto::facilityId)
                .collect(Collectors.toSet());

        return facilityDao.getFacilitiesForMap().stream()
                .filter(f -> type == null || f.type().name().equals(type))
                .map(f -> {
                    List<EventDto> courses = coursesByFacility.getOrDefault(f.id(), List.of());
                    return new FacilityMapItemDto(
                            f,
                            statusOf(now, courses, reservedByOthersNow.contains(f.id())),
                            courses,
                            myReservations.contains(f.id()));
                })
                .filter(item -> status == null || item.status() == status)
                .filter(item -> !onlyReserved || item.hasReservation())
                .toList();
    }

    private FacilityStatus statusOf(LocalDateTime now, List<EventDto> todayCourses, boolean reservedByOthers) {
        if (!clubHours.isOpenAt(now))
            return FacilityStatus.CLOSED;
        LocalTime time = now.toLocalTime();
        boolean courseInProgress = todayCourses.stream()
                .anyMatch(c -> !time.isBefore(c.startTime()) && time.isBefore(c.endTime()));
        if (courseInProgress)
            return FacilityStatus.COURSE;
        return reservedByOthers ? FacilityStatus.RESERVED : FacilityStatus.OPEN;
    }

    private static boolean isActiveAt(BookingSlotDto booking, LocalDateTime now) {
        return !now.isBefore(booking.reservedAt()) && now.isBefore(booking.reservedAt().plus(BOOKING_DURATION));
    }
}
