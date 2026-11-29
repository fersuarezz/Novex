package giis.ips.service.booking;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingCancellation;
import giis.ips.domain.model.booking.BookingDay;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.BookingSlot;
import giis.ips.domain.model.booking.CancellableBooking;
import giis.ips.domain.model.booking.CancellationPolicy;
import giis.ips.domain.model.booking.CancellationReason;
import giis.ips.domain.model.booking.CancellationStatus;
import giis.ips.domain.model.booking.CancelledBookingDto;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.client.ClientDao;
import giis.ips.service.course.CourseDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.repair.RepairOrderDao;
import jakarta.annotation.Nullable;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class BookingServiceImpl implements BookingService {

    private static final Logger logger = LoggerFactory.getLogger(BookingServiceImpl.class);

    /** Mismo formato que las fechas de la página de reservas. */
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final BookingDao bookingDao;
    private final FacilityDao facilityDao;
    private final CourseDao courseDao;
    private final ClientDao clientDao;
    private final RentalDao rentalDao;
    private final RepairOrderDao repairOrderDao;
    private final ClubHours clubHours;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    public long book(long clientId, NewBookingDto booking) throws ApplicationException {
        logger.info("Client {} booking facility {} at {} for {} hour(s) with partners {}",
                clientId, booking.facilityId(), booking.start(), booking.hours(), booking.partnerNifs());

        FacilityDto facility = bookableFacility(booking.facilityId());
        BookingSlot slot = validateSlot(booking.start(), booking.hours());
        validateGroupSize(facility, booking.partnerNifs().size());
        if (!clientDao.existsActive(clientId))
            throw new ValidationException("booking.clientNotFound");

        bookingDao.lockFacility(facility.id());
        LocalDate day = slot.start().toLocalDate();
        if (rentalDao.existsActiveOn(facility.id(), day))
            throw new ValidationException("booking.rented");
        List<RepairOrderDto> repairs = repairOrderDao.findBlockingBetween(facility.id(),
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        if (repairs.stream().anyMatch(repair -> blocks(repair, slot)))
            throw new ValidationException("booking.underRepair");
        Optional<Course> course = clashingCourse(facility.id(), slot, repairs);
        if (course.isPresent())
            throw new ValidationException("booking.courseClash", course.get().name());
        if (freePlaces(facility, overlappingBookings(facility.id(), slot), slot) == 0)
            throw isCollective(facility)
                    ? new ValidationException("booking.slotTaken")
                    : new ValidationException("booking.slotFull", facility.capacity());

        // Se comprueba a todos los miembros y se informa de todos los fallos antes de gastar ningún bono
        List<MemberProblem> problems = new ArrayList<>();
        Optional<Long> ownPass = validateMember(clientId, null, facility, slot, problems);
        Map<Long, Long> partnerPasses = new LinkedHashMap<>();
        List<PartnerDto> partners = new ArrayList<>();
        for (PartnerDto partner : findPartners(booking.partnerNifs())) {
            if (!partner.isKnown() || partner.id() == clientId) {
                problems.add(new MemberProblem(partner.nif(), "notFound", List.of()));
                continue;
            }
            validateMember(partner.id(), partner.nif(), facility, slot, problems)
                    .ifPresent(pass -> {
                        partnerPasses.put(partner.id(), pass);
                        partners.add(partner);
                    });
        }
        if (!problems.isEmpty())
            throw new BookingMembersException(problems);

        long ownBookingId = bookingDao.insert(ownPass.orElseThrow(), facility.id(), slot.start(), slot.hours(), clientId);
        List<Long> partnerBookingIds = partnerPasses.values().stream()
                .map(pass -> bookingDao.insert(pass, facility.id(), slot.start(), slot.hours(), clientId))
                .toList();
        logger.info("Client {} booked facility {} at {} for {} member(s)",
                clientId, facility.id(), slot.start(), 1 + partnerPasses.size());
        auditLog.record(AuditActor.user(clientId), AuditAction.BOOKING_CREATED, ownBookingId, AuditDetails.of(
                "facility", facility.name(),
                "start", slot.start(),
                "hours", slot.hours(),
                "partners", partners.isEmpty() ? null : partners.stream().map(PartnerDto::name).toList(),
                "partnerNifs", partners.isEmpty() ? null : partners.stream().map(PartnerDto::nif).toList(),
                "partnerBookingIds", partnerBookingIds.isEmpty() ? null : partnerBookingIds));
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
    public List<PartnerDto> findPartners(@Nullable List<String> nifs) {
        List<String> normalized = normalizeNifs(nifs);
        Map<String, PartnerDto> found = clientDao.findActiveByNifs(normalized).stream()
                .collect(Collectors.toMap(PartnerDto::nif, Function.identity()));
        return normalized.stream()
                .map(nif -> found.getOrDefault(nif, PartnerDto.unknown(nif)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> addPartner(long clientId, @Nullable List<String> partnerNifs, String nif)
            throws ApplicationException {
        PartnerDto partner = findPartner(clientId, nif);
        List<String> group = new ArrayList<>(normalizeNifs(partnerNifs));
        if (!group.contains(partner.nif()))
            group.add(partner.nif());
        return group;
    }

    @Override
    public List<String> removePartner(@Nullable List<String> partnerNifs, String nif) {
        String removed = PartnerDto.normalizeNif(nif);
        return normalizeNifs(partnerNifs).stream()
                .filter(partner -> !partner.equals(removed))
                .toList();
    }

    /**
     * DNI tal como se guardan, sin vacíos ni repetidos.
     */
    private static List<String> normalizeNifs(@Nullable List<String> nifs) {
        return new NewBookingDto(0, null, nifs).partnerNifs();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailableSlotDto> availableSlots(long facilityId, LocalDate date, int hours)
            throws ApplicationException {
        if (!BookingSlot.isValidHours(hours))
            throw new ValidationException("booking.invalidHours", BookingSlot.MIN_HOURS, BookingSlot.MAX_HOURS);
        return availableSlots(bookableFacility(facilityId), date, hours);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingFormData formData(long clientId, @Nullable Long facilityId, @Nullable LocalDate date,
                                    @Nullable Integer hours) {
        List<FacilityDto> facilities = facilityDao.getAll().stream()
                .filter(f -> f.type().isBookable())
                .toList();
        Map<String, Long> typeCounts = facilities.stream()
                .collect(Collectors.groupingBy(f -> f.type().name(), TreeMap::new, Collectors.counting()));

        // Días que se ofrecen: de hoy al día en que acaba el plazo de 72 horas
        LocalDate today = LocalDate.now(clock);
        LocalDate lastDay = LocalDateTime.now(clock).plus(BookingSlot.MAX_AHEAD).toLocalDate();
        List<BookingDay> days = today.datesUntil(lastDay.plusDays(1))
                .map(day -> new BookingDay(day, clubHours.isOpenOn(day.getDayOfWeek())))
                .toList();

        LocalDate day = date != null && !date.isBefore(today) && !date.isAfter(lastDay) ? date : today;
        int duration = hours != null && BookingSlot.isValidHours(hours) ? hours : BookingSlot.MIN_HOURS;
        FacilityDto facility = facilityId == null ? null : facilities.stream()
                .filter(f -> f.id() == facilityId)
                .findFirst()
                .orElse(null);
        Map<String, Integer> passes = bookingDao.countUnusedPasses(clientId);
        CancellationStatus cancellations = cancellationStatus(clientId);
        if (facility == null)
            return new BookingFormData(facilities, passes, typeCounts, days, null, day, duration, List.of(), List.of(),
                    cancellations);

        // Reservas del socio del mismo tipo que pueden caer en algún periodo de 24 horas con alguna franja del día
        List<ActiveBooking> sameType = bookingDao.findActiveOfClientByTypeStrictlyBetween(clientId,
                facility.type().name(), day.atStartOfDay().minus(BookingSlot.DAY).minus(BookingSlot.MAX_DURATION),
                day.plusDays(1).atStartOfDay().plus(BookingSlot.DAY).plus(BookingSlot.MAX_DURATION));
        List<ClientBookingDto> dayBookings = bookingDao.findByClient(clientId).stream()
                .filter(b -> b.status() == BookingStatus.ACTIVE && b.start().toLocalDate().equals(day))
                .sorted(Comparator.comparing(ClientBookingDto::start))
                .toList();

        // Sus reservas en esta instalación ese día se ven como suyas, en lugar de las franjas libres que pisan
        List<BookingSlot> mine = dayBookings.stream()
                .filter(b -> b.facilityId() == facility.id())
                .map(b -> new BookingSlot(b.start(), b.hours()))
                .toList();
        List<AvailableSlotDto> slots = new ArrayList<>();
        for (AvailableSlotDto slot : availableSlots(facility, day, duration)) {
            BookingSlot candidate = new BookingSlot(day.atTime(slot.start()), duration);
            if (mine.stream().noneMatch(candidate::overlaps))
                slots.add(slot.withOverLimit(findHoursLimitConflict(sameType, candidate).isPresent()));
        }
        mine.forEach(own -> slots.add(AvailableSlotDto.mine(own.start().toLocalTime(), own.end().toLocalTime())));
        slots.sort(Comparator.comparing(AvailableSlotDto::start));
        return new BookingFormData(facilities, passes, typeCounts, days, facility, day, duration, slots, dayBookings,
                cancellations);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientBookingDto> listMine(long clientId) {
        LocalDateTime now = LocalDateTime.now(clock);
        // findByClient las da de la más reciente a la más antigua; aquí se ven de la más cercana a la más lejana
        List<ClientBookingDto> upcoming = new ArrayList<>(bookingDao.findByClient(clientId).stream()
                .filter(b -> !b.isPast(now))
                .toList());
        Collections.reverse(upcoming);
        return upcoming;
    }

    @Override
    public List<CancelledBookingDto> cancelForCourse(long courseId, long facilityId, CourseSchedule schedule) {
        bookingDao.lockFacility(facilityId);
        LocalDateTime now = LocalDateTime.now(clock);
        List<ActiveBooking> clashing = bookingDao.findActiveByFacilityBetween(facilityId,
                        schedule.startDate().atStartOfDay().minus(BookingSlot.MAX_DURATION),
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
        String facilityName = auditCancelledBySystem(AuditAction.BOOKING_CANCELLED_BY_COURSE, facilityId, clashing,
                AuditDetails.of("courseId", courseId));
        return clashing.stream()
                .map(b -> new CancelledBookingDto(b.clientName(), facilityName, b.start(), b.hours()))
                .toList();
    }

    @Override
    public List<CancelledBookingDto> cancelByClub(long facilityId, LocalDateTime from, LocalDateTime to,
                                                  CancellationReason reason) {
        if (reason == CancellationReason.COURSE)
            throw new IllegalArgumentException("Los cursos cancelan con cancelForCourse");
        bookingDao.lockFacility(facilityId);
        LocalDateTime now = LocalDateTime.now(clock);
        List<ActiveBooking> clashing = bookingDao.findActiveByFacilityBetween(facilityId,
                        from.minus(BookingSlot.MAX_DURATION), to)
                .stream()
                .filter(b -> b.slot().end().isAfter(now))
                .filter(b -> b.start().isBefore(to) && b.slot().end().isAfter(from))
                .toList();
        if (clashing.isEmpty())
            return List.of();

        bookingDao.cancelByClub(clashing.stream().map(ActiveBooking::id).toList(), reason);
        logger.info("Club cancelled {} booking(s) in facility {} ({})", clashing.size(), facilityId, reason);
        String facilityName = facilityDao.getById(facilityId).map(FacilityDto::name).orElse("");
        return clashing.stream()
                .map(b -> new CancelledBookingDto(b.clientName(), facilityName, b.start(), b.hours()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public int countBookingsForRepair(long facilityId, LocalDateTime from, LocalDateTime to) {
        return bookingDao.countForRepair(facilityId, from, to);
    }

    @Override
    public int cancelBookingsForRepair(long facilityId, LocalDateTime from, LocalDateTime to) {
        // Antes de cancelarlas, para anotar de quién eran: las que coinciden en algún momento con [from, to)
        List<ActiveBooking> affected = bookingDao.findActiveByFacilityBetween(facilityId,
                        from.minus(BookingSlot.MAX_DURATION), to)
                .stream()
                .filter(b -> b.slot().start().isBefore(to) && b.slot().end().isAfter(from))
                .toList();
        int cancelled = bookingDao.cancelForRepair(facilityId, from, to);
        logger.info("Repair order cancelled {} booking(s) in facility {} between {} and {}",
                cancelled, facilityId, from, to);
        auditCancelledBySystem(AuditAction.BOOKING_CANCELLED_BY_REPAIR, facilityId, affected, AuditDetails.NONE);
        return cancelled;
    }

    @Override
    public BookingCancellation cancel(long clientId, long bookingId) throws ApplicationException {
        logger.info("Client {} cancelling booking {}", clientId, bookingId);
        CancellableBooking booking = bookingDao.findCancellable(bookingId)
                .filter(b -> b.clientId() == clientId)
                .orElseThrow(() -> new ValidationException("booking.cancel.notFound"));
        if (booking.status() != BookingStatus.ACTIVE)
            throw new ValidationException("booking.cancel.alreadyCancelled");
        if (booking.isCancelRequested())
            throw new ValidationException("booking.cancel.alreadyRequested");
        LocalDateTime now = LocalDateTime.now(clock);
        if (!CancellationPolicy.canCancel(booking.start(), now))
            throw new ValidationException("booking.cancel.tooLate", CancellationPolicy.MIN_NOTICE.toHours());
        Optional<LocalDateTime> blocked = activeBlock(clientId);
        if (blocked.isPresent())
            throw new ValidationException("booking.cancel.blocked", DATE_TIME.format(blocked.get()));

        FacilityDto facility = facilityDao.getById(booking.facilityId())
                .orElseThrow(() -> new ValidationException("booking.facilityNotFound"));
        bookingDao.lockFacility(facility.id());
        boolean refund = CancellationPolicy.refunds(booking.start(), now);
        if (!isCollective(facility)) {
            cancelOwn(booking, facility, now);
            return new BookingCancellation(BookingCancellation.Outcome.CANCELLED, refund, penalize(clientId, now));
        }

        // En grupo: los que siguen sin haber pedido cancelar deben llegar al aforo mínimo
        List<CancellableBooking> group = bookingDao.findActiveGroup(facility.id(), booking.start(), booking.bookedBy());
        List<CancellableBooking> staying = group.stream()
                .filter(member -> member.id() != booking.id() && !member.isCancelRequested())
                .toList();
        if (staying.size() >= facility.effectiveMinCapacity()) {
            cancelOwn(booking, facility, now);
            return new BookingCancellation(BookingCancellation.Outcome.CANCELLED, refund, penalize(clientId, now));
        }
        if (!staying.isEmpty()) {
            bookingDao.requestCancel(booking.id(), now);
            logger.info("Client {} requested to cancel group booking {}: {} member(s) left, {} needed",
                    clientId, bookingId, staying.size(), facility.effectiveMinCapacity());
            auditLog.record(AuditActor.user(clientId), AuditAction.BOOKING_CANCEL_REQUESTED, booking.id(),
                    bookingDetails(booking, facility).with("usesToReturn", refund ? 1 : 0));
            // La solicitud ya cuenta para la penalización, aunque la reserva siga en pie
            return new BookingCancellation(BookingCancellation.Outcome.REQUESTED, refund, penalize(clientId, now));
        }

        // Era el último: se cancela la de todo el grupo
        cancelOwn(booking, facility, now);
        for (CancellableBooking member : group) {
            if (member.id() != booking.id()) {
                boolean memberRefund = cancelOne(member, now);
                auditLog.record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLED_BY_GROUP, member.id(),
                        AuditDetails.of("clientId", member.clientId(), "causedByBookingId", booking.id())
                                .with("facility", facility.name())
                                .with("start", member.start())
                                .with("hours", member.hours())
                                .with("usesReturned", memberRefund ? 1 : 0));
                penalize(member.clientId(), now);
            }
        }
        logger.info("Group booking of facility {} at {} cancelled by all its members", facility.id(), booking.start());
        return new BookingCancellation(BookingCancellation.Outcome.GROUP_CANCELLED, refund, penalize(clientId, now));
    }

    @Override
    @Transactional(readOnly = true)
    public CancellationStatus cancellationStatus(long clientId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<LocalDateTime> blocked = bookingDao.findBlockedUntil(clientId);
        if (blocked.isPresent() && blocked.get().isAfter(now))
            return new CancellationStatus(0, blocked.get());
        return new CancellationStatus(bookingDao.countCancelledByClientSince(clientId, countingSince(blocked, now)),
                null);
    }

    /**
     * Cancela la reserva de un miembro. El uso se le devuelve según la antelación con la que lo pidió: ahora o,
     * si había pedido cancelar antes, cuando lo pidió.
     *
     * @return si se le ha devuelto el uso
     */
    private boolean cancelOne(CancellableBooking booking, LocalDateTime now) {
        LocalDateTime askedAt = booking.isCancelRequested() ? booking.cancelRequestedAt() : now;
        boolean refund = CancellationPolicy.refunds(booking.start(), askedAt);
        bookingDao.cancelByClient(booking.id(), now, refund);
        return refund;
    }

    /** Cancela la reserva que ha pedido cancelar el propio socio y lo deja en el registro de auditoría. */
    private void cancelOwn(CancellableBooking booking, FacilityDto facility, LocalDateTime now) {
        boolean refund = cancelOne(booking, now);
        auditLog.record(AuditActor.user(booking.clientId()), AuditAction.BOOKING_CANCELLED, booking.id(),
                bookingDetails(booking, facility).with("usesReturned", refund ? 1 : 0));
    }

    private static AuditDetails bookingDetails(CancellableBooking booking, FacilityDto facility) {
        return AuditDetails.of("facility", facility.name(), "start", booking.start(), "hours", booking.hours());
    }

    /**
     * Si el socio llega a {@link CancellationPolicy#PENALTY_CANCELLATIONS} cancelaciones en los últimos 7 días, le
     * prohíbe cancelar durante {@link CancellationPolicy#PENALTY_DURATION}: puede seguir reservando, pero si no va
     * pierde el uso. Mientras está penalizado no se le vuelve a penalizar, y las cancelaciones de antes de que
     * acabara la penalización ya no cuentan.
     *
     * @return hasta cuándo no puede cancelar, si se le acaba de penalizar
     */
    @Nullable
    private LocalDateTime penalize(long clientId, LocalDateTime now) {
        Optional<LocalDateTime> blocked = bookingDao.findBlockedUntil(clientId);
        if (blocked.isPresent() && blocked.get().isAfter(now))
            return null;
        int count = bookingDao.countCancelledByClientSince(clientId, countingSince(blocked, now));
        if (count < CancellationPolicy.PENALTY_CANCELLATIONS)
            return null;
        LocalDateTime until = now.plus(CancellationPolicy.PENALTY_DURATION);
        bookingDao.blockUntil(clientId, until);
        auditLog.record(AuditActor.SYSTEM, AuditAction.BOOKING_CANCELLATIONS_BLOCKED, clientId,
                AuditDetails.of("clientId", clientId, "cancellations", count,
                        "until", until.truncatedTo(ChronoUnit.SECONDS)));
        logger.info("Client {} blocked from cancelling until {} after {} cancellations", clientId, until, count);
        return until;
    }

    /**
     * Desde cuándo cuentan las cancelaciones: los últimos 7 días, pero no las de antes de acabar la última
     * penalización.
     */
    private static LocalDateTime countingSince(Optional<LocalDateTime> lastBlock, LocalDateTime now) {
        LocalDateTime since = now.minus(CancellationPolicy.PENALTY_WINDOW);
        return lastBlock.filter(since::isBefore).orElse(since);
    }

    private Optional<LocalDateTime> activeBlock(long clientId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return bookingDao.findBlockedUntil(clientId).filter(until -> until.isAfter(now));
    }

    /**
     * Horas del día a las que empieza una franja libre de esa duración: dentro del horario del club y del plazo de
     * 72 horas, sin curso ni orden de reparación, sin que la instalación esté alquilada a una empresa ese día y con
     * sitio en todas sus horas.
     */
    private List<AvailableSlotDto> availableSlots(FacilityDto facility, LocalDate date, int hours) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime latestStart = now.plus(BookingSlot.MAX_AHEAD);
        if (!clubHours.isOpenOn(date.getDayOfWeek()) || date.isBefore(now.toLocalDate())
                || rentalDao.existsActiveOn(facility.id(), date))
            return List.of();
        List<RepairOrderDto> repairs = repairOrderDao.findBlockingBetween(facility.id(),
                date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        List<Course> courses = coursesOn(facility.id(), date, repairs);
        List<ActiveBooking> bookings = bookingDao.findActiveByFacilityBetween(facility.id(),
                date.atStartOfDay().minus(BookingSlot.MAX_DURATION), date.plusDays(1).atStartOfDay());

        List<AvailableSlotDto> slots = new ArrayList<>();
        for (LocalTime time = clubHours.opening(); fitsInClubHours(time, hours); time = time.plus(BookingSlot.HOUR)) {
            BookingSlot slot = new BookingSlot(date.atTime(time), hours);
            if (!slot.start().isAfter(now) || slot.start().isAfter(latestStart)
                    || courses.stream().anyMatch(c -> clashes(c, slot))
                    || repairs.stream().anyMatch(repair -> blocks(repair, slot)))
                continue;
            int free = freePlaces(facility, bookings, slot);
            if (free > 0)
                slots.add(new AvailableSlotDto(time, isCollective(facility) ? null : free));
        }
        return slots;
    }

    private FacilityDto bookableFacility(long facilityId) throws ValidationException {
        FacilityDto facility = facilityDao.getById(facilityId)
                .orElseThrow(() -> new ValidationException("booking.facilityNotFound"));
        if (!facility.type().isBookable())
            throw new ValidationException("booking.notBookable");
        return facility;
    }

    private BookingSlot validateSlot(LocalDateTime start, int hours) throws ValidationException {
        if (start == null)
            throw new ValidationException("booking.startRequired");
        if (!BookingSlot.isValidHours(hours))
            throw new ValidationException("booking.invalidHours", BookingSlot.MIN_HOURS, BookingSlot.MAX_HOURS);
        BookingSlot slot = new BookingSlot(start, hours);
        if (!slot.isOnTheHour())
            throw new ValidationException("booking.notOnTheHour");
        if (!clubHours.isOpenOn(start.getDayOfWeek()) || start.toLocalTime().isBefore(clubHours.opening())
                || !fitsInClubHours(start.toLocalTime(), hours))
            throw new ValidationException("booking.outsideClubHours", clubHours.opening(), clubHours.closing());
        LocalDateTime now = LocalDateTime.now(clock);
        if (!start.isAfter(now))
            throw new ValidationException("booking.pastStart");
        if (start.isAfter(now.plus(BookingSlot.MAX_AHEAD)))
            throw new ValidationException("booking.tooFarAhead", BookingSlot.MAX_AHEAD.toHours());
        return slot;
    }

    private boolean fitsInClubHours(LocalTime start, int hours) {
        long endSecond = start.toSecondOfDay() + BookingSlot.HOUR.multipliedBy(hours).toSeconds();
        return endSecond <= clubHours.closing().toSecondOfDay();
    }

    private static boolean isCollective(FacilityDto facility) {
        return facility.type().bookType() == BookType.COLLECTIVE;
    }

    /**
     * Plazas que quedan en la franja, mirando cada una de sus horas. Las de uso individual admiten tantas reservas
     * a la vez como aforo tenga la instalación; las de uso colectivo son para un único grupo, en exclusiva, así que
     * quedan libres (1) o no (0).
     */
    private static int freePlaces(FacilityDto facility, List<ActiveBooking> bookings, BookingSlot slot) {
        int free = isCollective(facility) ? 1 : facility.capacity();
        for (LocalDateTime hour : slot.hourStarts()) {
            long taken = bookings.stream().filter(b -> b.slot().covers(hour)).count();
            free = (int) Math.min(free, isCollective(facility) ? (taken == 0 ? 1 : 0) : facility.capacity() - taken);
        }
        return Math.max(0, free);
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
     * {@code problems}: no tener usos de un bono del tipo de la instalación o pasar de
     * {@link BookingSlot#MAX_HOURS_PER_DAY} horas de ese tipo de instalación en algún periodo de 24 horas. Estar
     * penalizado no impide reservar: la penalización solo prohíbe cancelar.
     *
     * @param nif DNI del miembro del grupo, o null si es el socio que reserva
     */
    private Optional<Long> validateMember(long clientId, String nif, FacilityDto facility, BookingSlot slot,
                                          List<MemberProblem> problems) {
        String type = facility.type().name();
        Optional<Long> pass = bookingDao.findOldestPassIdWithUses(clientId, type);
        if (pass.isEmpty())
            problems.add(new MemberProblem(nif, "noPass", List.of(facility.name())));
        // Las que pueden caer en algún periodo de 24 horas con la nueva; las que empiezan hasta 2 horas antes aún pueden seguir
        List<ActiveBooking> sameType = bookingDao.findActiveOfClientByTypeStrictlyBetween(clientId, type,
                slot.start().minus(BookingSlot.DAY).minus(BookingSlot.MAX_DURATION), slot.end().plus(BookingSlot.DAY));
        findHoursLimitConflict(sameType, slot).ifPresent(other -> problems.add(new MemberProblem(nif, "hoursLimit", List.of(
                other.facilityName() != null ? other.facilityName() : facility.name(),
                DATE.format(other.start()), other.start().toLocalTime(), BookingSlot.MAX_HOURS_PER_DAY))));
        return pass;
    }

    /**
     * Comprueba que, con la nueva franja, el socio no pase de {@link BookingSlot#MAX_HOURS_PER_DAY} horas del mismo
     * tipo de instalación en ningún periodo de 24 horas seguidas. Como las reservas empiezan a una hora en punto,
     * basta con mirar los periodos que empiezan en cada hora en punto y pisan la nueva franja; de cada reserva solo
     * cuentan las horas que caen dentro del periodo.
     *
     * @param sameType reservas activas del socio del mismo tipo de instalación alrededor de la franja
     * @return una de las reservas del periodo en el que se pasa, para el aviso; vacío si no se pasa en ninguno
     */
    private static Optional<ActiveBooking> findHoursLimitConflict(List<ActiveBooking> sameType, BookingSlot slot) {
        LocalDateTime firstFrom = slot.start().minus(BookingSlot.DAY).plus(BookingSlot.HOUR);
        for (LocalDateTime start = firstFrom; start.isBefore(slot.end()); start = start.plus(BookingSlot.HOUR)) {
            LocalDateTime from = start;
            LocalDateTime to = from.plus(BookingSlot.DAY);
            List<ActiveBooking> inPeriod = sameType.stream()
                    .filter(b -> hoursBetween(b.slot(), from, to) > 0)
                    .toList();
            int hours = hoursBetween(slot, from, to)
                    + inPeriod.stream().mapToInt(b -> hoursBetween(b.slot(), from, to)).sum();
            if (hours > BookingSlot.MAX_HOURS_PER_DAY)
                return inPeriod.stream().findFirst();
        }
        return Optional.empty();
    }

    /**
     * Horas de la franja que caen en {@code [from, to)}.
     */
    private static int hoursBetween(BookingSlot slot, LocalDateTime from, LocalDateTime to) {
        return (int) slot.hourStarts().stream().filter(h -> !h.isBefore(from) && h.isBefore(to)).count();
    }

    /**
     * Anota cada reserva que la aplicación cancela por otra acción, con el uso del bono que se devuelve.
     *
     * @param cause lo que la ha provocado, que va delante de los datos de la reserva
     * @return el nombre de la instalación
     */
    private String auditCancelledBySystem(AuditAction action, long facilityId, List<ActiveBooking> cancelled,
                                          AuditDetails cause) {
        if (cancelled.isEmpty())
            return "";
        String facilityName = facilityDao.getById(facilityId).map(FacilityDto::name).orElse("");
        cancelled.forEach(b -> auditLog.record(AuditActor.SYSTEM, action, b.id(), cause
                .with("clientId", b.clientId())
                .with("client", b.clientName())
                .with("facility", facilityName)
                .with("start", b.start())
                .with("hours", b.hours())
                .with("usesReturned", 2)));
        return facilityName;
    }

    private static boolean blocks(RepairOrderDto repair, BookingSlot slot) {
        return repair.startsAt().isBefore(slot.end()) && repair.endsAt().isAfter(slot.start());
    }

    private Optional<Course> clashingCourse(long facilityId, BookingSlot slot, List<RepairOrderDto> repairs) {
        return coursesOn(facilityId, slot.start().toLocalDate(), repairs).stream()
                .filter(course -> clashes(course, slot))
                .findFirst();
    }

    private List<Course> coursesOn(long facilityId, LocalDate date, List<RepairOrderDto> repairs) {
        return courseDao.findByFacilityBetween(facilityId, date, date).stream()
                .filter(course -> course.schedule().occursOn(date))
                .filter(course -> !course.schedule().isCancelledOn(date, repairs))
                .toList();
    }

    private static boolean clashes(Course course, BookingSlot slot) {
        return slot.overlaps(slot.start().toLocalDate(), course.schedule().startTime(), course.schedule().endTime());
    }

    private List<ActiveBooking> overlappingBookings(long facilityId, BookingSlot slot) {
        return bookingDao.findActiveByFacilityBetween(facilityId, slot.start().minus(BookingSlot.MAX_DURATION), slot.end())
                .stream()
                .filter(b -> b.slot().overlaps(slot))
                .toList();
    }
}
