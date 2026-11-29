package giis.ips.service.ticket;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketFilter;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.*;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.booking.BookingService;
import giis.ips.service.course.CourseService;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.repair.RepairOrderDao;
import giis.ips.service.pool.PoolMeasurementDao;
import giis.ips.service.rental.RentalService;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional
public class TicketServiceImpl implements TicketService{

    private final static Logger logger = LoggerFactory.getLogger(TicketServiceImpl.class);

    static final int ASSIGNMENT_WINDOW_HOURS = 24;
    static final int REASSIGNMENT_WINDOW_HOURS = 72;
    static final int MAX_REPAIR_HOURS = 999;

    private final TicketDao ticketDao;
    private final TicketEventDao ticketEventDao;
    private final UserDao userDao;
    private final EmployeeDao employeeDao;
    private final FacilityDao facilityDao;
    private final PoolMeasurementDao poolDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceDao;
    private final RepairOrderDao repairOrderDao;
    private final BookingService bookingService;
    private final CourseService courseService;
    private final ClubHours clubHours;
    private final RentalService rentalService;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    @Retryable(includes = DuplicateKeyException.class, maxRetries = 1)
    public long report(long employeeId, NewTicketDto newTicket) throws ValidationException {
        logger.info("Employee with ID: {} reporting ticket of type: {} on facility with ID: {}",
                employeeId, newTicket.type(), newTicket.facilityId());

        if (newTicket.type() == null) {
            throw new ValidationException("ticket.typeRequired");
        }
        if (newTicket.description() == null || newTicket.description().isBlank()) {
            throw new ValidationException("ticket.descriptionRequired");
        }
        if (newTicket.facilityId() == null
                || !facilityDao.exists(newTicket.facilityId())) {
            throw new ValidationException("ticket.facilityNotFound");
        }
        if (newTicket.poolMeasurementId() != null
                && !poolDao.belongsToFacility(newTicket.poolMeasurementId(), newTicket.facilityId())) {
            throw new ValidationException("ticket.poolMeasurementNotFound");
        }

        Optional<TicketDto> existingTicket = ticketDao.findIfAlreadyReported(newTicket.type(), newTicket.facilityId());
        long ticketId;
        TicketDto ticket;

        if (existingTicket.isEmpty()) {
            ticketId = ticketDao.create(newTicket.type(), newTicket.facilityId());
            ticketEventDao.newCreated(new NewCreatedEventDto(ticketId, employeeId, newTicket.description(), newTicket.poolMeasurementId()));
            ticket = ticketDao.fetchTicket(ticketId).orElseThrow(() -> new IllegalStateException("Ticket " + ticketId + " recién creado no encontrado"));
            logger.info("Created new ticket with ID: {}", ticketId);
            auditLog.record(AuditActor.user(employeeId), AuditAction.TICKET_REPORTED, ticketId,
                    reportDetails(newTicket, false));

        } else {
            ticket = existingTicket.orElseThrow(() -> new IllegalArgumentException("Ticket recién comprobado que existe no encontrado"));
            ticketId = ticket.id();
            ensureNoRepairOrder(ticketId);
            ticketEventDao.newReported(new NewReportedEventDto(ticketId, employeeId, ticket.status(), newTicket.description(), newTicket.poolMeasurementId()));
            logger.info("Ticket already reported today, added report to existing ticket with ID: {}", ticketId);
            auditLog.record(AuditActor.user(employeeId), AuditAction.TICKET_REPORTED, ticketId,
                    reportDetails(newTicket, true));
        }

        if (ticket.assigneeId() == null) {
            long assigneeId = getEmployeesForAssigningTo(newTicket.facilityId(), ASSIGNMENT_WINDOW_HOURS).stream()
                    .findFirst()
                    .map(UserDto::id)
                    .orElseThrow(() -> new ValidationException("ticket.noAvailableEmployee"));
            int rows = ticketDao.assignTo(ticketId, assigneeId);
            if (rows != 1) {
                throw new IllegalStateException("Asignar el ticket " + ticketId + " modificó " + rows + " filas en vez de 1");
            }
            ticketEventDao.newAssigned(new NewAssignedEventDto(ticketId, null, ticket.status(), null, assigneeId));
            logger.info("Assigned ticket with ID: {} to employee with ID: {}", ticketId, assigneeId);
            auditLog.record(AuditActor.SYSTEM, AuditAction.TICKET_ASSIGNED, ticketId,
                    assignmentDetails(null, assigneeId));
        }
        return ticketId;
    }

    @Override
    @Transactional(rollbackFor = ValidationException.class)
    public void reassignOpenTicketsOf(long employeeId) throws ValidationException {
        logger.info("Reassigning open tickets of employee with ID: {}", employeeId);

        for (TicketDto ticket : ticketDao.fetchOpenAssignedTo(employeeId)) {
            long newAssigneeId = getEmployeesForAssigningTo(ticket.facilityId(), REASSIGNMENT_WINDOW_HOURS).stream()
                    .findFirst()
                    .map(UserDto::id)
                    .orElseThrow(() -> new ValidationException("ticket.noAvailableEmployee"));
            int rows = ticketDao.assignTo(ticket.id(), newAssigneeId);
            if (rows != 1) {
                throw new IllegalStateException("Reasignar el ticket " + ticket.id() + " modificó " + rows + " filas en vez de 1");
            }
            ticketEventDao.newAssigned(new NewAssignedEventDto(ticket.id(), null, ticket.status(), employeeId, newAssigneeId));
            logger.info("Reassigned ticket with ID: {} from employee {} to employee {}", ticket.id(), employeeId, newAssigneeId);
            auditLog.record(AuditActor.SYSTEM, AuditAction.TICKET_ASSIGNED, ticket.id(),
                    assignmentDetails(employeeId, newAssigneeId));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketDto> getTicketsVisibleTo(long employeeId) {
        logger.info("Fetching tickets visible to employee with ID: {}", employeeId);

        if (userDao.isAdmin(employeeId)) {
            return ticketDao.fetchAllTickets();
        }
        return ticketDao.fetchTicketsCreatedReportedOrAssignedTo(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TicketDto> getTicketsPageVisibleTo(long employeeId, TicketFilter filter, Pageable pageable) {
        logger.info("Fetching page {} (size {}) of tickets visible to employee with ID: {} filtered by {}",
                pageable.getPageNumber(), pageable.getPageSize(), employeeId, filter);

        List<TicketDto> all = filter(getTicketsVisibleTo(employeeId), filter);
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = Math.min(from + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(from, to), pageable, all.size());
    }

    private List<TicketDto> filter(List<TicketDto> tickets, TicketFilter f) {
        Set<Long> reported = f.reporterId() == null ? null : ticketEventDao.fetchTicketIdsReportedBy(f.reporterId());
        return tickets.stream()
                .filter(t -> f.from() == null || !t.openedOn().isBefore(f.from()))
                .filter(t -> f.to() == null || !t.openedOn().isAfter(f.to()))
                .filter(t -> f.type() == null || t.type() == f.type())
                .filter(t -> f.assigneeId() == null || f.assigneeId().equals(t.assigneeId()))
                .filter(t -> reported == null || reported.contains(t.id()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TicketDetailDto getEventsFromTicket(long employeeId, long ticketId) throws NotFoundException {
        logger.info("Employee with ID: {} fetching detail of ticket with ID: {}", employeeId, ticketId);
        TicketDto ticket = getVisibleTicket(employeeId, ticketId); // Asegurar que existe y employee tiene permisos
        List<TicketEventDto> events = withRepairMilestones(ticketEventDao.getLinkedTo(ticketId), ticketId);

        String facilityName = facilityDao.getById(ticket.facilityId())
                .map(FacilityDto::name)
                .orElse(null);

        List<UserDto> assignable = userDao.isAdmin(employeeId)
                ? getEmployeesForReassigning(ticket)
                : List.of();

        return new TicketDetailDto(ticket, facilityName, events, getUsersInEvents(events), assignable);
    }

    @Override
    public void comment(long employeeId, long ticketId, String comment)
            throws NotFoundException, ValidationException {
        logger.info("Employee with ID: {} commenting on ticket with ID: {}", employeeId, ticketId);

        if (comment == null || comment.isBlank()) {
            throw new ValidationException("ticket.commentRequired");
        }

        TicketDto dto = getVisibleTicket(employeeId, ticketId);
        if (dto.status() == TicketStatus.CLOSED) {
            throw new ValidationException("ticket.alreadyClosed");
        }

        ensureNoRepairOrder(ticketId);

        boolean answersInfoRequest = dto.status() == TicketStatus.PENDING_RESPONSE
                && ticketEventDao.isReporter(ticketId, employeeId);

        if (answersInfoRequest && ticketDao.changeStatus(ticketId, TicketStatus.ASSIGNED) == 0) {
            throw new NotFoundException("notFound", ticketId);
        }

        ticketEventDao.newCommented(new NewCommentedEventDto(ticketId, employeeId, dto.status(), dto.status(), comment));
        auditLog.record(AuditActor.user(employeeId), AuditAction.TICKET_COMMENTED, ticketId, AuditDetails.of(
                "comment", comment,
                "fromStatus", answersInfoRequest ? dto.status() : null,
                "toStatus", answersInfoRequest ? TicketStatus.ASSIGNED : null));

        if (answersInfoRequest) {
            ticketEventDao.newInfoAnswered(new NewInfoAnsweredEventDto(ticketId, null, dto.status()));
            logger.info("Reporter answered ticket with ID: {}, status changed from {} to {}",
                    ticketId, dto.status(), TicketStatus.ASSIGNED);
        }
    }

    @Override
    public void close(long employeeId, long ticketId, String comment)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Employee with ID: {} closing ticket with ID: {}", employeeId, ticketId);

        if (comment == null || comment.isBlank()) {
            throw new ValidationException("ticket.commentRequired");
        }
        if (!ticketDao.isAssignedTo(ticketId, employeeId)) {
            throw new ForbiddenException("forbidden");
        }

        TicketStatus previous = ticketDao.fetchTicket(ticketId)
                .orElseThrow(() -> new NotFoundException("notFound", ticketId))
                .status();
        if (previous == TicketStatus.CLOSED) {
            throw new ValidationException("ticket.alreadyClosed");
        }
        ensureNoRepairOrder(ticketId);

        if (ticketDao.changeStatus(ticketId, TicketStatus.CLOSED) == 0) {
            throw new NotFoundException("notFound", ticketId);
        }

        ticketEventDao.newCommented(new NewCommentedEventDto(ticketId, employeeId, previous, previous, comment));
        ticketEventDao.newClosed(new NewClosedEventDto(ticketId, employeeId, previous));
        logger.info("Ticket with ID: {} closed, status changed from {} to {}", ticketId, previous, TicketStatus.CLOSED);
        auditLog.record(AuditActor.user(employeeId), AuditAction.TICKET_CLOSED, ticketId, AuditDetails.of(
                "comment", comment,
                "fromStatus", previous,
                "toStatus", TicketStatus.CLOSED));
    }

    @Override
    public void requestInfo(long employeeId, long ticketId, String comment)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Employee with ID: {} requesting info on ticket with ID: {}", employeeId, ticketId);

        if (comment == null || comment.isBlank()) {
            throw new ValidationException("ticket.commentRequired");
        }
        if (!ticketDao.isAssignedTo(ticketId, employeeId)) {
            throw new ForbiddenException("forbidden");
        }

        TicketStatus previous = ticketDao.fetchTicket(ticketId)
                .orElseThrow(() -> new NotFoundException("notFound", ticketId))
                .status();
        if (previous == TicketStatus.CLOSED) {
            throw new ValidationException("ticket.alreadyClosed");
        }
        ensureNoRepairOrder(ticketId);

        boolean changesStatus = previous != TicketStatus.PENDING_RESPONSE;

        if (changesStatus && ticketDao.changeStatus(ticketId, TicketStatus.PENDING_RESPONSE) == 0) {
            throw new NotFoundException("notFound", ticketId);
        }

        ticketEventDao.newCommented(new NewCommentedEventDto(ticketId, employeeId, previous, previous, comment));
        auditLog.record(AuditActor.user(employeeId), AuditAction.TICKET_INFO_REQUESTED, ticketId, AuditDetails.of(
                "comment", comment,
                "fromStatus", changesStatus ? previous : null,
                "toStatus", changesStatus ? TicketStatus.PENDING_RESPONSE : null));

        if (changesStatus) {
            ticketEventDao.newInfoRequested(new NewInfoRequestedEventDto(ticketId, employeeId, previous));
            logger.info("Info requested on ticket with ID: {}, status changed from {} to {}", ticketId, previous, TicketStatus.PENDING_RESPONSE);
        } else {
            logger.info("Info requested on ticket with ID: {}, status was already {}, not changed", ticketId, previous);
        }
    }

    @Override
    @Transactional(rollbackFor = ValidationException.class)
    public void adminReassign(long adminId, long ticketId, Long newAssigneeId)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Admin with ID: {} reassigning ticket with ID: {} to employee with ID: {}", adminId, ticketId, newAssigneeId);

        TicketDto ticket = getTicketAsAdmin(adminId, ticketId);
        if (ticket.status() == TicketStatus.CLOSED) {
            throw new ValidationException("ticket.alreadyClosed");
        }
        if (Objects.equals(newAssigneeId, ticket.assigneeId())) {
            throw new ValidationException("ticket.sameAssignee");
        }
        ensureNoRepairOrder(ticketId);
        if (newAssigneeId != null && getEmployeesForAssigningTo(ticket.facilityId(), REASSIGNMENT_WINDOW_HOURS).stream()
                .noneMatch(employee -> employee.id() == newAssigneeId)) {
            throw new ValidationException("ticket.assigneeNotEligible");
        }

        if (newAssigneeId == null) {
            if (ticketDao.unAssign(ticketId) != 1) {
                throw new NotFoundException("notFound", ticketId);
            }
            ticketEventDao.newUnassigned(new NewUnassignedEventDto(ticketId, adminId, ticket.status(), ticket.assigneeId()));
        } else {
            if (ticketDao.assignTo(ticketId, newAssigneeId) != 1) {
                throw new NotFoundException("notFound", ticketId);
            }
            ticketEventDao.newAssigned(new NewAssignedEventDto(ticketId, adminId, ticket.status(), ticket.assigneeId(), newAssigneeId));
        }
        logger.info("Ticket with ID: {} reassigned from employee {} to employee {}", ticketId, ticket.assigneeId(), newAssigneeId);
        auditLog.record(AuditActor.user(adminId), AuditAction.TICKET_REASSIGNED, ticketId,
                assignmentDetails(ticket.assigneeId(), newAssigneeId));
    }

    @Override
    @Transactional(rollbackFor = ValidationException.class)
    public void adminChangeStatus(long adminId, long ticketId, TicketStatus newStatus)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Admin with ID: {} changing status of ticket with ID: {} to {}", adminId, ticketId, newStatus);

        TicketDto ticket = getTicketAsAdmin(adminId, ticketId);
        if (ticket.status() == TicketStatus.CLOSED) {
            throw new ValidationException("ticket.alreadyClosed");
        }
        if (newStatus == ticket.status()) {
            throw new ValidationException("ticket.sameStatus");
        }
        ensureNoRepairOrder(ticketId);

        if (ticketDao.changeStatus(ticketId, newStatus) != 1) {
            throw new NotFoundException("notFound", ticketId);
        }

        if (newStatus == TicketStatus.CLOSED) {
            ticketEventDao.newClosed(new NewClosedEventDto(ticketId, adminId, ticket.status()));
        } else {
            ticketEventDao.newStatusChanged(new NewStatusChangedEventDto(ticketId, adminId, ticket.status(), newStatus));
        }
        logger.info("Ticket with ID: {} status changed manually from {} to {}", ticketId, ticket.status(), newStatus);
        auditLog.record(AuditActor.user(adminId),
                newStatus == TicketStatus.CLOSED ? AuditAction.TICKET_CLOSED : AuditAction.TICKET_STATUS_CHANGED,
                ticketId, AuditDetails.of("fromStatus", ticket.status(), "toStatus", newStatus));
    }

    private AuditDetails reportDetails(NewTicketDto newTicket, boolean addedToExisting) {
        return AuditDetails.of(
                "type", newTicket.type(),
                "facility", facilityName(newTicket.facilityId()),
                "description", newTicket.description(),
                "poolMeasurementId", newTicket.poolMeasurementId(),
                "addedToExisting", addedToExisting);
    }

    /** Quién la tenía y quién la tiene ahora, con sus nombres; un nulo es «sin asignar». */
    private AuditDetails assignmentDetails(Long previousAssigneeId, Long newAssigneeId) {
        return AuditDetails.of(
                "previousAssignee", fullName(previousAssigneeId),
                "previousAssigneeId", previousAssigneeId,
                "newAssignee", fullName(newAssigneeId),
                "newAssigneeId", newAssigneeId);
    }

    private String facilityName(long facilityId) {
        return facilityDao.getById(facilityId).map(FacilityDto::name).orElse(null);
    }

    private static LocalDateTime toMinutes(LocalDateTime dateTime) {
        return dateTime.truncatedTo(ChronoUnit.MINUTES);
    }

    private String fullName(Long userId) {
        return userId == null ? null
                : userDao.getById(userId).map(user -> user.name() + " " + user.surname()).orElse(null);
    }

    @Override
    public int openRepairOrder(long employeeId, long ticketId, LocalDateTime startsAt, Integer estimatedHours, String actions)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Employee with ID: {} opening repair order on ticket with ID: {} from {} for {} hour(s)",
                employeeId, ticketId, startsAt, estimatedHours);

        LocalDateTime now = LocalDateTime.now(clock);
        OpeningPlan plan = planOpening(employeeId, ticketId, startsAt, estimatedHours, actions, now);

        // La incidencia no cambia de estado
        long orderId = repairOrderDao.insert(ticketId, plan.ticket().facilityId(), employeeId, actions, estimatedHours,
                now, plan.start(), plan.end());
        ticketEventDao.newRepairOpened(new NewRepairOpenedEventDto(ticketId, employeeId, plan.ticket().status(),
                actions, plan.start(), plan.end(), estimatedHours));

        int bookings = bookingService.cancelBookingsForRepair(plan.ticket().facilityId(), plan.start(), plan.end());
        int sessions = courseService.countSessionsAffectedByRepair(plan.ticket().facilityId(), plan.start(), plan.end());
        int rentals = rentalService.cancelForRepair(plan.ticket().facilityId(), plan.start(), plan.end(), ticketId);
        logger.info("Repair order with ID: {} opened on ticket with ID: {}, from {} to {}",
                orderId, ticketId, plan.start(), plan.end());
        auditLog.record(AuditActor.user(employeeId), AuditAction.REPAIR_ORDER_OPENED, ticketId, AuditDetails.of(
                "facility", facilityName(plan.ticket().facilityId()),
                "repairActions", actions,
                "start", toMinutes(plan.start()),
                "end", toMinutes(plan.end()),
                "hours", estimatedHours,
                "cancelledBookings", bookings,
                "cancelledSessions", sessions,
                "cancelledRentals", rentals));
        return bookings + sessions + rentals;
    }

    @Override
    public int previewOpenRepairOrder(long employeeId, long ticketId, LocalDateTime startsAt, Integer estimatedHours,
                                      String actions)
            throws ForbiddenException, NotFoundException, ValidationException {
        OpeningPlan plan = planOpening(employeeId, ticketId, startsAt, estimatedHours, actions,
                LocalDateTime.now(clock));
        return bookingService.countBookingsForRepair(plan.ticket().facilityId(), plan.start(), plan.end())
                + courseService.countSessionsAffectedByRepair(plan.ticket().facilityId(), plan.start(), plan.end())
                + rentalService.countForRepair(plan.ticket().facilityId(), plan.start(), plan.end());
    }

    private OpeningPlan planOpening(long employeeId, long ticketId, LocalDateTime startsAt, Integer estimatedHours,
                                    String actions, LocalDateTime now)
            throws ForbiddenException, NotFoundException, ValidationException {
        if (startsAt == null) {
            throw new ValidationException("repair.startRequired");
        }
        // Se permite empezarlo en el mninuto actual
        if (startsAt.isBefore(now.truncatedTo(ChronoUnit.MINUTES))) {
            throw new ValidationException("repair.startInPast");
        }
        LocalDateTime start = startsAt.isBefore(now) ? now : startsAt;
        if (estimatedHours == null || estimatedHours < 1 || estimatedHours > MAX_REPAIR_HOURS) {
            throw new ValidationException("repair.invalidHours");
        }
        if (actions == null || actions.isBlank()) {
            throw new ValidationException("repair.actionsRequired");
        }
        if (!ticketDao.isAssignedTo(ticketId, employeeId)) {
            throw new ForbiddenException("forbidden");
        }

        TicketDto ticket = ticketDao.fetchTicket(ticketId)
                .orElseThrow(() -> new NotFoundException("notFound", ticketId));
        if (ticket.status() == TicketStatus.CLOSED) {
            throw new ValidationException("ticket.alreadyClosed");
        }

        repairOrderDao.lockFacility(ticket.facilityId());
        if (repairOrderDao.findUnfinishedByTicket(ticketId, now).isPresent()) {
            throw new ValidationException("repair.alreadyOpen");
        }

        LocalDateTime expectedEnd = clubHours.plusOpenTime(start, Duration.ofHours(estimatedHours));

        if (!repairOrderDao.findBlockingBetween(ticket.facilityId(), start, expectedEnd).isEmpty()) {
            throw new ValidationException("repair.facilityInRepair");
        }
        return new OpeningPlan(ticket, start, expectedEnd);
    }

    private record OpeningPlan(TicketDto ticket, LocalDateTime start, LocalDateTime end) {
    }

    @Override
    public int extendRepairOrder(long employeeId, long ticketId, Integer estimatedHours)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Employee with ID: {} extending repair order of ticket with ID: {} to {} hour(s)",
                employeeId, ticketId, estimatedHours);

        LocalDateTime now = LocalDateTime.now(clock);
        ExtensionPlan plan = planExtension(employeeId, ticketId, estimatedHours, now);
        RepairOrderDto order = plan.order();
        long facilityId = plan.ticket().facilityId();

        if (repairOrderDao.extend(order.id(), estimatedHours, plan.newEnd(), now) != 1) {
            throw new ValidationException("repair.notOpen");
        }
        ticketEventDao.newRepairExtended(new NewRepairExtendedEventDto(ticketId, employeeId, plan.ticket().status(),
                order.startsAt(), plan.newEnd(), estimatedHours));

        int bookings = bookingService.cancelBookingsForRepair(facilityId, order.expectedEndAt(), plan.newEnd());
        int sessions = courseService.countSessionsAffectedByExtension(facilityId, order.expectedEndAt(), plan.newEnd());
        int rentals = rentalService.cancelForRepair(facilityId, order.expectedEndAt(), plan.newEnd(), ticketId);
        logger.info("Repair order with ID: {} of ticket with ID: {} extended from {} to {}",
                order.id(), ticketId, order.expectedEndAt(), plan.newEnd());
        auditLog.record(AuditActor.user(employeeId), AuditAction.REPAIR_ORDER_EXTENDED, ticketId, AuditDetails.of(
                "facility", facilityName(facilityId),
                "previousHours", order.estimatedHours(),
                "hours", estimatedHours,
                "previousEnd", toMinutes(order.expectedEndAt()),
                "end", toMinutes(plan.newEnd()),
                "cancelledBookings", bookings,
                "cancelledSessions", sessions,
                "cancelledRentals", rentals));
        return bookings + sessions + rentals;
    }

    @Override
    public int previewExtendRepairOrder(long employeeId, long ticketId, Integer estimatedHours)
            throws ForbiddenException, NotFoundException, ValidationException {
        ExtensionPlan plan = planExtension(employeeId, ticketId, estimatedHours, LocalDateTime.now(clock));
        long facilityId = plan.ticket().facilityId();
        return bookingService.countBookingsForRepair(facilityId, plan.order().expectedEndAt(), plan.newEnd())
                + courseService.countSessionsAffectedByExtension(facilityId, plan.order().expectedEndAt(), plan.newEnd())
                + rentalService.countForRepair(facilityId, plan.order().expectedEndAt(), plan.newEnd());
    }

    private ExtensionPlan planExtension(long employeeId, long ticketId, Integer estimatedHours, LocalDateTime now)
            throws ForbiddenException, NotFoundException, ValidationException {
        if (estimatedHours == null || estimatedHours < 1 || estimatedHours > MAX_REPAIR_HOURS) {
            throw new ValidationException("repair.invalidHours");
        }
        if (!ticketDao.isAssignedTo(ticketId, employeeId)) {
            throw new ForbiddenException("forbidden");
        }

        TicketDto ticket = ticketDao.fetchTicket(ticketId)
                .orElseThrow(() -> new NotFoundException("notFound", ticketId));
        repairOrderDao.lockFacility(ticket.facilityId());

        RepairOrderDto order = repairOrderDao.findUnfinishedByTicket(ticketId, now)
                .orElseThrow(() -> new ValidationException("repair.notOpen"));
        if (estimatedHours <= order.estimatedHours()) {
            throw new ValidationException("repair.mustExtend");
        }

        LocalDateTime newEnd = clubHours.plusOpenTime(order.startsAt(), Duration.ofHours(estimatedHours));
        boolean clashes = repairOrderDao.findBlockingBetween(ticket.facilityId(), order.expectedEndAt(), newEnd).stream()
                .anyMatch(other -> other.id() != order.id());
        if (clashes) {
            throw new ValidationException("repair.facilityInRepair");
        }
        return new ExtensionPlan(ticket, order, newEnd);
    }

    private record ExtensionPlan(TicketDto ticket, RepairOrderDto order, LocalDateTime newEnd) {
    }

    @Override
    public void closeRepairOrder(long employeeId, long ticketId)
            throws ForbiddenException, NotFoundException, ValidationException {
        logger.info("Employee with ID: {} closing repair order of ticket with ID: {}", employeeId, ticketId);

        // Solo el asignado, aunque sea administrador: otro administrador no puede cerrarla
        if (!ticketDao.isAssignedTo(ticketId, employeeId)) {
            throw new ForbiddenException("forbidden");
        }
        TicketDto ticket = ticketDao.fetchTicket(ticketId)
                .orElseThrow(() -> new NotFoundException("notFound", ticketId));
        LocalDateTime now = LocalDateTime.now(clock);
        RepairOrderDto order = repairOrderDao.findUnfinishedByTicket(ticketId, now)
                .orElseThrow(() -> new ValidationException("repair.notOpen"));

        if (repairOrderDao.close(order.id(), employeeId, now) != 1) {
            throw new ValidationException("repair.notOpen");
        }
        ticketEventDao.newRepairClosed(new NewRepairClosedEventDto(ticketId, employeeId, ticket.status(),
                order.startsAt(), now));
        logger.info("Repair order with ID: {} of ticket with ID: {} closed", order.id(), ticketId);
        auditLog.record(AuditActor.user(employeeId), AuditAction.REPAIR_ORDER_CLOSED, ticketId, AuditDetails.of(
                "facility", facilityName(ticket.facilityId()),
                "start", toMinutes(order.startsAt()),
                "end", toMinutes(order.expectedEndAt())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RepairOrderDto> getCurrentRepairOrder(long ticketId) {
        return repairOrderDao.findUnfinishedByTicket(ticketId, LocalDateTime.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> getTicketIdsInRepair() {
        return repairOrderDao.findTicketIdsInRepair(LocalDateTime.now(clock));
    }

    /**
     * Una orden en curso o programada bloquea cualquier cambio en la incidencia.
     */
    private void ensureNoRepairOrder(long ticketId) throws ValidationException {
        if (repairOrderDao.findUnfinishedByTicket(ticketId, LocalDateTime.now(clock)).isPresent()) {
            throw new ValidationException("ticket.inRepair");
        }
    }

    /**
     * Añade a los eventos guardados el inicio y el fin de cada orden de reparación que ya han llegado, que no se
     * guardan porque ocurren solos con el paso del tiempo. El fin solo se añade si no se cerró a mano antes, ya que
     * entonces el cierre está guardado como evento.
     */
    private List<TicketEventDto> withRepairMilestones(List<TicketEventDto> stored, long ticketId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<TicketEventDto> events = new ArrayList<>(stored);
        for (RepairOrderDto order : repairOrderDao.findByTicket(ticketId)) {
            boolean closedEarly = order.closedAt() != null && order.closedAt().isBefore(order.expectedEndAt());
            boolean closedBeforeStart = closedEarly && !order.closedAt().isAfter(order.startsAt());
            if (!order.startsAt().isAfter(now) && !closedBeforeStart) {
                events.add(milestone(TicketEventType.REPAIR_STARTED, order, order.startsAt()));
            }
            if (!closedEarly && !order.expectedEndAt().isAfter(now)) {
                events.add(milestone(TicketEventType.REPAIR_FINISHED, order, order.expectedEndAt()));
            }
        }
        // Orden estable: a igual fecha, los guardados (p. ej. la apertura) van antes que los calculados
        events.sort(Comparator.comparing(TicketEventDto::createdAt));
        return events;
    }

    private static TicketEventDto milestone(TicketEventType type, RepairOrderDto order, LocalDateTime at) {
        return new TicketEventDto(0, type, null, null, null, at, order.ticketId(), null, null, null, null,
                order.startsAt(), order.expectedEndAt(), order.estimatedHours());
    }


    private TicketDto getTicketAsAdmin(long adminId, long ticketId) throws ForbiddenException, NotFoundException {
        if (!userDao.isAdmin(adminId)) {
            throw new ForbiddenException("forbidden");
        }
        return ticketDao.fetchTicket(ticketId).orElseThrow(() -> new NotFoundException("notFound", ticketId));
    }

    private Map<Long, UserDto> getUsersInEvents(List<TicketEventDto> events) {
        return events.stream()
                .flatMap(e -> Stream.of(e.actorId(), e.previousAssigneeId(), e.newAssigneeId()))
                .filter(Objects::nonNull)
                .distinct()
                .map(userDao::getById)
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(UserDto::id, Function.identity()));
    }

    private TicketDto getVisibleTicket(long employeeId, long ticketId) throws NotFoundException {
        Optional<TicketDto> ticket = userDao.isAdmin(employeeId)
                ? ticketDao.fetchTicket(ticketId)
                : ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(employeeId, ticketId);
        return ticket.orElseThrow(() -> new NotFoundException("notFound", ticketId)); // NotFound en vez de forbidden por seguridad
    }

    private List<UserDto> getEmployeesForReassigning(TicketDto ticket) {
        List<UserDto> employees = new ArrayList<>(getEmployeesForAssigningTo(ticket.facilityId(), REASSIGNMENT_WINDOW_HOURS));

        // El asignado actual se muestra aunque ya no cumpla los requisitos, para no aparecer como sin asignar
        Long assigneeId = ticket.assigneeId();
        if (assigneeId != null && employees.stream().noneMatch(employee -> employee.id() == assigneeId)) {
            userDao.getById(assigneeId).ifPresent(employees::add);
        }
        return employees;
    }

    private List<UserDto> getEmployeesForAssigningTo(long facilityId, int windowHours) {
        List<UserDto> workers = employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(facilityId);
        List<Long> workerIds = workers.stream()
                .map(UserDto::id)
                .toList();

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime limit = now.plusHours(windowHours);

        Set<Long> workingInWindow = now.toLocalDate().datesUntil(limit.toLocalDate().plusDays(1)) // Días que toca la ventana
                .flatMap(day -> {
                    // Trabajadores con permiso
                    Set<Long> absent = absenceDao.findApprovedCovering(day).stream()
                            .map(AbsenceRequestDto::userId)
                            .collect(Collectors.toSet());


                    return workdayDao.getActiveOn(workerIds, day).stream() // Con contrato vigente
                            // Trabajan este día
                            .filter(w -> w.activeDays().contains(day.getDayOfWeek()))
                            // trabajan en (ahora, ahora + ventana)
                            .filter(w -> {
                                LocalDateTime shiftStart = day.atTime(w.startHour());
                                LocalDateTime shiftEnd = shiftStart.plusHours(w.type().getDailyHours());
                                return shiftStart.isBefore(limit) && shiftEnd.isAfter(now);
                            })
                            .map(WorkdayDto::userId)
                            // sin permiso
                            .filter(userId -> !absent.contains(userId));
                })
                .collect(Collectors.toSet());

        return workers.stream()
                .filter(worker -> workingInWindow.contains(worker.id()))
                .toList();
    }
}
