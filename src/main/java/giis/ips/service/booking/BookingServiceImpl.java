package giis.ips.service.booking;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.BookingSlot;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class BookingServiceImpl implements BookingService {

    private static final Logger logger = LoggerFactory.getLogger(BookingServiceImpl.class);

    /** Mismo formato que las fechas de la página de reservas. */
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final BookingDao bookingDao;
    private final FacilityDao facilityDao;
    private final CourseDao courseDao;
    private final ClientDao clientDao;
    private final ClubHours clubHours;
    private final Clock clock;

    @Override
    public long book(long clientId, NewBookingDto booking) throws ApplicationException {
        logger.info("Client {} booking facility {} at {} with partners {}",
                clientId, booking.facilityId(), booking.start(), booking.partnerNifs());

        FacilityDto facility = facilityDao.getById(booking.facilityId())
                .orElseThrow(() -> new ValidationException("booking.facilityNotFound"));
        BookingSlot slot = validateSlot(booking.start());
        validateGroupSize(facility, booking.partnerNifs().size());
        if (!clientDao.existsActive(clientId))
            throw new ValidationException("booking.clientNotFound");

        bookingDao.lockFacility(facility.id());
        Optional<Course> course = clashingCourse(facility.id(), slot);
        if (course.isPresent())
            throw new ValidationException("booking.courseClash", course.get().name());
        int taken = overlappingBookings(facility.id(), slot).size();
        if (freePlaces(facility, taken) == 0)
            throw isCollective(facility)
                    ? new ValidationException("booking.slotTaken")
                    : new ValidationException("booking.slotFull", facility.capacity());

        // Se comprueba a todos los miembros y se informa de todos los fallos antes de gastar ningún bono
        List<MemberProblem> problems = new ArrayList<>();
        Optional<Long> ownPass = validateMember(clientId, null, facility, slot, problems);
        Map<Long, Long> partnerPasses = new LinkedHashMap<>();
        for (PartnerDto partner : findPartners(booking.partnerNifs())) {
            if (!partner.isKnown() || partner.id() == clientId) {
                problems.add(new MemberProblem(partner.nif(), "notFound", List.of()));
                continue;
            }
            validateMember(partner.id(), partner.nif(), facility, slot, problems)
                    .ifPresent(pass -> partnerPasses.put(partner.id(), pass));
        }
        if (!problems.isEmpty())
            throw new BookingMembersException(problems);

        long ownBookingId = bookingDao.insert(ownPass.orElseThrow(), facility.id(), slot.start(), clientId);
        partnerPasses.values().forEach(pass -> bookingDao.insert(pass, facility.id(), slot.start(), clientId));
        logger.info("Client {} booked facility {} at {} for {} member(s)",
                clientId, facility.id(), slot.start(), 1 + partnerPasses.size());
        return ownBookingId;
    }

    @Override
    @Transactional(readOnly = true)
    public PartnerDto findPartner(long clientId, String nif) throws ApplicationException {
        String normalized = PartnerDto.normalizeNif(nif);
        if (normalized.isEmpty())
            throw new ValidationException("booking.partnerNifRequired");
        PartnerDto partner = findPartners(List.of(normalized)).get(0);
        if (!partner.isKnown())
            throw new ValidationException("booking.partnerNotFound", normalized);
        if (partner.id() == clientId)
            throw new ValidationException("booking.partnerIsYou");
        return partner;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartnerDto> findPartners(List<String> nifs) {
        Map<String, PartnerDto> found = clientDao.findActiveByNifs(nifs).stream()
                .collect(Collectors.toMap(PartnerDto::nif, Function.identity()));
        return nifs.stream()
                .map(nif -> found.getOrDefault(nif, PartnerDto.unknown(nif)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailableSlotDto> availableSlots(long facilityId, LocalDate date) throws ApplicationException {
        FacilityDto facility = facilityDao.getById(facilityId)
                .orElseThrow(() -> new ValidationException("booking.facilityNotFound"));
        LocalDateTime now = LocalDateTime.now(clock);
        if (!clubHours.isOpenOn(date.getDayOfWeek()) || date.isBefore(now.toLocalDate()))
            return List.of();

        List<Course> courses = coursesOn(facilityId, date);
        List<ActiveBooking> bookings = bookingDao.findActiveByFacilityBetween(facilityId,
                date.atStartOfDay().minus(BookingSlot.DURATION), date.plusDays(1).atStartOfDay());

        List<AvailableSlotDto> slots = new ArrayList<>();
        for (LocalTime time = clubHours.opening(); fitsInClubHours(time); time = time.plus(BookingSlot.DURATION)) {
            BookingSlot slot = new BookingSlot(date.atTime(time));
            if (!slot.start().isAfter(now) || courses.stream().anyMatch(c -> clashes(c, slot)))
                continue;
            int free = freePlaces(facility, (int) bookings.stream().filter(b -> overlaps(b, slot)).count());
            if (free > 0)
                slots.add(new AvailableSlotDto(time, isCollective(facility) ? null : free));
        }
        return slots;
    }

    @Override
    @Transactional(readOnly = true)
    public BookingFormData formData(long clientId) {
        return new BookingFormData(facilityDao.getAll(), bookingDao.countUnusedPasses(clientId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientBookingDto> listMine(long clientId) {
        return bookingDao.findByClient(clientId);
    }

    @Override
    public List<CancelledBookingDto> cancelForCourse(long courseId, long facilityId, CourseSchedule schedule) {
        bookingDao.lockFacility(facilityId);
        LocalDateTime now = LocalDateTime.now(clock);
        List<ActiveBooking> clashing = bookingDao.findActiveByFacilityBetween(facilityId,
                        schedule.startDate().atStartOfDay().minus(BookingSlot.DURATION),
                        schedule.endDate().plusDays(1).atStartOfDay())
                .stream()
                .filter(b -> b.slot().end().isAfter(now))
                .filter(b -> schedule.sessionDates()
                        .anyMatch(date -> b.slot().overlaps(date, schedule.startTime(), schedule.endTime())))
                .toList();
        if (clashing.isEmpty())
            return List.of();

        bookingDao.cancelByCourse(clashing.stream().map(ActiveBooking::id).toList(), courseId);
        logger.info("Course {} cancelled {} booking(s) in facility {}", courseId, clashing.size(), facilityId);
        String facilityName = facilityDao.getById(facilityId).map(FacilityDto::name).orElse("");
        return clashing.stream()
                .map(b -> new CancelledBookingDto(b.clientName(), facilityName, b.start()))
                .toList();
    }

    private BookingSlot validateSlot(LocalDateTime start) throws ValidationException {
        if (start == null)
            throw new ValidationException("booking.startRequired");
        BookingSlot slot = new BookingSlot(start);
        if (!slot.isOnTheHour())
            throw new ValidationException("booking.notOnTheHour");
        if (!clubHours.isOpenOn(start.getDayOfWeek()) || start.toLocalTime().isBefore(clubHours.opening())
                || !fitsInClubHours(start.toLocalTime()))
            throw new ValidationException("booking.outsideClubHours", clubHours.opening(), clubHours.closing());
        if (!start.isAfter(LocalDateTime.now(clock)))
            throw new ValidationException("booking.pastStart");
        return slot;
    }

    private boolean fitsInClubHours(LocalTime start) {
        long endSecond = start.toSecondOfDay() + BookingSlot.DURATION.toSeconds();
        return endSecond <= clubHours.closing().toSecondOfDay();
    }

    private static boolean isCollective(FacilityDto facility) {
        return facility.type().typeUsage() == TypeUsage.COLLECTIVE;
    }

    /**
     * Plazas que quedan en una franja con {@code taken} reservas activas. Las de uso individual admiten tantas
     * reservas como aforo tenga la instalación; las de uso colectivo son para un único grupo, en exclusiva, así que
     * quedan libres (1) o no (0).
     */
    private static int freePlaces(FacilityDto facility, int taken) {
        if (isCollective(facility))
            return taken == 0 ? 1 : 0;
        return Math.max(0, facility.capacity() - taken);
    }

    /**
     * En las de uso individual reserva solo el socio; en las de uso colectivo el grupo, contándole a él, debe
     * tener al menos el aforo mínimo de la instalación y no superar su aforo.
     */
    private static void validateGroupSize(FacilityDto facility, int partners) throws ValidationException {
        if (!isCollective(facility)) {
            if (partners > 0)
                throw new ValidationException("booking.individualOnly");
            return;
        }
        int min = facility.effectiveMinCapacity();
        int max = facility.capacity();
        if (1 + partners < min)
            throw new ValidationException("booking.groupTooSmall", min, max);
        if (1 + partners > max)
            throw new ValidationException("booking.groupTooBig", max);
    }

    /**
     * Comprueba que el miembro pueda reservar y devuelve el bono que gastará. Lo que no cumpla se añade a
     * {@code problems}.
     *
     * @param nif DNI del miembro del grupo, o null si es el socio que reserva
     */
    private Optional<Long> validateMember(long clientId, String nif, FacilityDto facility, BookingSlot slot,
                                          List<MemberProblem> problems) {
        Optional<Long> pass = bookingDao.findUnusedPass(clientId, facility.type().name());
        if (pass.isEmpty())
            problems.add(new MemberProblem(nif, "noPass", List.of(facility.name())));
        List<ActiveBooking> near = bookingDao.findActiveOfClientStrictlyBetween(clientId, facility.id(),
                slot.start().minus(BookingSlot.MIN_GAP), slot.start().plus(BookingSlot.MIN_GAP));
        if (!near.isEmpty())
            problems.add(new MemberProblem(nif, "tooSoon", List.of(facility.name(),
                    DATE.format(near.get(0).start()), near.get(0).start().toLocalTime())));
        return pass;
    }

    private Optional<Course> clashingCourse(long facilityId, BookingSlot slot) {
        return coursesOn(facilityId, slot.start().toLocalDate()).stream()
                .filter(course -> clashes(course, slot))
                .findFirst();
    }

    private List<Course> coursesOn(long facilityId, LocalDate date) {
        return courseDao.findByFacilityBetween(facilityId, date, date).stream()
                .filter(course -> course.schedule().occursOn(date))
                .toList();
    }

    private static boolean clashes(Course course, BookingSlot slot) {
        return slot.overlaps(slot.start().toLocalDate(), course.schedule().startTime(), course.schedule().endTime());
    }

    private List<ActiveBooking> overlappingBookings(long facilityId, BookingSlot slot) {
        return bookingDao.findActiveByFacilityBetween(facilityId, slot.start().minus(BookingSlot.DURATION), slot.end())
                .stream()
                .filter(b -> overlaps(b, slot))
                .toList();
    }

    private static boolean overlaps(ActiveBooking booking, BookingSlot slot) {
        return booking.slot().start().isBefore(slot.end()) && slot.start().isBefore(booking.slot().end());
    }
}
