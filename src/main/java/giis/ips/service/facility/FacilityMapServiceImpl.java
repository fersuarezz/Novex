package giis.ips.service.facility;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.facility.map.BookedSlot;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.course.CourseDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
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

    // TODO: en un futuro se tendrá la duración de las reservas de las instalaciones.
    //  Mientras tanto se supone 60 minutos para el estado (MINE/RESERVED), el borde de "tu reserva más tarde"
    private final FacilityDao facilityDao;
    private final CourseDao courseDao;
    private final BookingDao bookingDao;
    private final ClubHours clubHours;

    private final Clock clock;

    @Override
    public List<FacilityMapItemDto> getMap(long userId, String type, FacilityStatus status, boolean onlyMine,
                                           boolean showClientNames) {
        logger.info("Fetching facility map for user {} with type filter {}, status filter {} and only mine {}",
                userId, type, status, onlyMine);
        LocalDateTime now = LocalDateTime.now(clock);

        Map<Long, List<Course>> coursesByFacility = courseDao.findOn(now.toLocalDate()).stream()
                .collect(Collectors.groupingBy(Course::facilityId));


        List<BookingSlotDto> bookings = bookingDao.getBookingsOn(now.toLocalDate());

        // Instalaciones en las que al usuario le queda alguna reserva hoy (la que está en marcha o las siguientes)
        Set<Long> myReservations = bookings.stream()
                .filter(b -> b.clientId() == userId && now.isBefore(endOf(b)))
                .map(BookingSlotDto::facilityId)
                .collect(Collectors.toSet());

        // Instalaciones que el usuario tiene reservadas en este instante
        Set<Long> reservedByMeNow = bookings.stream()
                .filter(b -> b.clientId() == userId && isActiveAt(b, now))
                .map(BookingSlotDto::facilityId)
                .collect(Collectors.toSet());

        // Instalaciones reservadas por otro socio en este instante
        Set<Long> reservedByOthersNow = bookings.stream()
                .filter(b -> b.clientId() != userId && isActiveAt(b, now))
                .map(BookingSlotDto::facilityId)
                .collect(Collectors.toSet());

        // Las reservas de hoy que no han terminado, por instalación y por hora, marcando las del usuario
        Map<Long, List<BookedSlot>> bookingsToday = bookings.stream()
                .filter(b -> now.isBefore(b.end()))
                .collect(Collectors.groupingBy(BookingSlotDto::facilityId,
                        Collectors.mapping(b -> new BookedSlot(b.reservedAt().toLocalTime(),
                                endOf(b).toLocalTime(), isActiveAt(b, now), b.clientId() == userId,
                                showClientNames && b.clientId() != userId ? b.clientName() : null),
                                Collectors.toList())));

        return facilityDao.getFacilitiesForMap().stream()
                .filter(f -> type == null || f.type().name().equals(type))
                .map(f -> {
                    List<Course> courses = coursesByFacility.getOrDefault(f.id(), List.of());
                    return new FacilityMapItemDto(
                            f,
                            statusOf(now, courses, reservedByMeNow.contains(f.id()),
                                    reservedByOthersNow.contains(f.id())),
                            courses,
                            bookingsToday.getOrDefault(f.id(), List.of()),
                            myReservations.contains(f.id()));
                })
                .filter(item -> status == null || item.status() == status)
                .filter(item -> !onlyMine || item.hasReservation())
                .toList();
    }

    private FacilityStatus statusOf(LocalDateTime now, List<Course> todayCourses,
                                    boolean reservedByMe, boolean reservedByOthers) {
        if (!clubHours.isOpenAt(now))
            return FacilityStatus.CLOSED;
        LocalTime time = now.toLocalTime();
        boolean courseInProgress = todayCourses.stream()
                .anyMatch(c -> c.schedule().isRunningAt(time));
        if (courseInProgress)
            return FacilityStatus.COURSE;
        if (reservedByMe)
            return FacilityStatus.MINE;
        return reservedByOthers ? FacilityStatus.RESERVED : FacilityStatus.OPEN;
    }

    private static boolean isActiveAt(BookingSlotDto booking, LocalDateTime now) {
        return !now.isBefore(booking.reservedAt()) && now.isBefore(endOf(booking));
    }

    private static LocalDateTime endOf(BookingSlotDto booking) {
        return booking.end();
    }
}
