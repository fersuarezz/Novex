package giis.ips.service.facility;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.map.BookedSlot;
import giis.ips.domain.model.facility.map.FacilityMapDto;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.repair.RepairOrderDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FacilityMapServiceImpl implements FacilityMapService {

    private final static Logger logger = LoggerFactory.getLogger(FacilityMapServiceImpl.class);

    private final FacilityDao facilityDao;
    private final CourseDao courseDao;
    private final BookingDao bookingDao;
    private final RepairOrderDao repairOrderDao;
    private final RentalDao rentalDao;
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
        List<FacilityMapDto> facilities = facilityDao.getFacilitiesForMap();
        Set<Long> collective = facilities.stream()
                .filter(f -> f.type().bookType() == BookType.COLLECTIVE)
                .map(FacilityMapDto::id)
                .collect(Collectors.toSet());

        // Las reservas que empiezan a la misma hora con la misma duración van juntas: en las de uso colectivo son las
        // de los miembros del grupo (cada uno tiene la suya) y en las de uso individual, las de todos los socios
        List<List<BookingSlotDto>> reservations = bySlot(bookingDao.getBookingsOn(now.toLocalDate()));

        // Instalaciones en las que al usuario le queda alguna reserva hoy (la que está en marcha o las siguientes)
        Set<Long> myReservations = reservations.stream()
                .filter(r -> includes(r, userId) && now.isBefore(endOf(r.get(0))))
                .map(r -> r.get(0).facilityId())
                .collect(Collectors.toSet());

        // Instalaciones que el usuario tiene reservadas en este instante
        Set<Long> reservedByMeNow = reservations.stream()
                .filter(r -> includes(r, userId) && isActiveAt(r.get(0), now))
                .map(r -> r.get(0).facilityId())
                .collect(Collectors.toSet());

        // Instalaciones reservadas por otros socios en este instante
        Set<Long> reservedByOthersNow = reservations.stream()
                .filter(r -> !includes(r, userId) && isActiveAt(r.get(0), now))
                .map(r -> r.get(0).facilityId())
                .collect(Collectors.toSet());

        // Las reservas de hoy que no han terminado, por instalación y por hora, marcando aquellas en las que está el usuario
        Map<Long, List<BookedSlot>> bookingsToday = reservations.stream()
                .filter(r -> now.isBefore(endOf(r.get(0))))
                .collect(Collectors.groupingBy(r -> r.get(0).facilityId(),
                        Collectors.mapping(r -> toBookedSlot(r, collective.contains(r.get(0).facilityId()),
                                userId, now, showClientNames), Collectors.toList())));

        return facilities.stream()
                .filter(f -> type == null || f.type().name().equals(type))
                .map(f -> {
                    List<Course> courses = coursesByFacility.getOrDefault(f.id(), List.of());
                    return new FacilityMapItemDto(
                            f,
                            statusOf(now, isUnderRepair(f.id(), now),
                                    rentalDao.existsActiveOn(f.id(), now.toLocalDate()), courses,
                                    reservedByMeNow.contains(f.id()), reservedByOthersNow.contains(f.id())),
                            courses,
                            bookingsToday.getOrDefault(f.id(), List.of()),
                            myReservations.contains(f.id()));
                })
                .filter(item -> status == null || item.status() == status)
                .filter(item -> !onlyMine || item.hasReservation())
                .toList();
    }

    /**
     * Si hay una orden de reparación en curso en este momento; las programadas para más tarde aún no la ponen en
     * reparación.
     */
    private boolean isUnderRepair(long facilityId, LocalDateTime now) {
        return !repairOrderDao.findBlockingBetween(facilityId, now, now.plusSeconds(1)).isEmpty();
    }

    /**
     * Con el club abierto, la reparación va antes que el alquiler y el alquiler antes que los cursos y las reservas:
     * una orden de reparación cancela el alquiler de ese día, y un alquiler no deja que haya cursos ni reservas.
     */
    private FacilityStatus statusOf(LocalDateTime now, boolean underRepair, boolean rented, List<Course> todayCourses,
                                    boolean reservedByMe, boolean reservedByOthers) {
        if (!clubHours.isOpenAt(now))
            return FacilityStatus.CLOSED;
        if (underRepair)
            return FacilityStatus.REPAIR;
        if (rented)
            return FacilityStatus.RENTED;
        LocalTime time = now.toLocalTime();
        boolean courseInProgress = todayCourses.stream()
                .anyMatch(c -> c.schedule().isRunningAt(time));
        if (courseInProgress)
            return FacilityStatus.COURSE;
        if (reservedByMe)
            return FacilityStatus.MINE;
        return reservedByOthers ? FacilityStatus.RESERVED : FacilityStatus.OPEN;
    }

    /**
     * Junta las reservas de la misma instalación que empiezan a la misma hora y duran lo mismo, en el orden en que
     * llegan.
     */
    private static List<List<BookingSlotDto>> bySlot(List<BookingSlotDto> bookings) {
        return List.copyOf(bookings.stream()
                .collect(Collectors.groupingBy(b -> List.of(b.facilityId(), b.reservedAt(), b.hours()),
                        LinkedHashMap::new, Collectors.toList()))
                .values());
    }

    private static boolean includes(List<BookingSlotDto> reservation, long userId) {
        return reservation.stream().anyMatch(b -> b.clientId() == userId);
    }

    private static BookedSlot toBookedSlot(List<BookingSlotDto> reservation, boolean group, long userId,
                                           LocalDateTime now, boolean showClientNames) {
        BookingSlotDto first = reservation.get(0);
        List<String> names = !showClientNames ? List.of() : reservation.stream()
                .filter(b -> b.clientId() != userId)
                .map(BookingSlotDto::clientName)
                .toList();
        return new BookedSlot(first.reservedAt().toLocalTime(), endOf(first).toLocalTime(),
                isActiveAt(first, now), includes(reservation, userId), group, reservation.size(), names);
    }

    private static boolean isActiveAt(BookingSlotDto booking, LocalDateTime now) {
        return !now.isBefore(booking.reservedAt()) && now.isBefore(endOf(booking));
    }

    private static LocalDateTime endOf(BookingSlotDto booking) {
        return booking.end();
    }
}
