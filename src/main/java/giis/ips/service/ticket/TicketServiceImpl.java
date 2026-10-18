package giis.ips.service.ticket;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.event.NewAssignedEventDto;
import giis.ips.domain.model.ticket.event.NewCommentedEventDto;
import giis.ips.domain.model.ticket.event.NewCreatedEventDto;
import giis.ips.domain.model.ticket.event.NewReportedEventDto;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.pool.PoolMeasurementDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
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

    private final TicketDao ticketDao;
    private final TicketEventDao ticketEventDao;
    private final UserDao userDao;
    private final FacilityDao facilityDao;
    private final PoolMeasurementDao poolDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceDao;
    private final Clock clock;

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

        } else {
            ticket = existingTicket.orElseThrow(() -> new IllegalArgumentException("Ticket recién comprobado que existe no encontrado"));
            ticketId = ticket.id();
            ticketEventDao.newReported(new NewReportedEventDto(ticketId, employeeId, ticket.status(), newTicket.description(), newTicket.poolMeasurementId()));
            logger.info("Ticket already reported today, added report to existing ticket with ID: {}", ticketId);
        }

        if (ticket.assigneeId() == null) {
            Optional<Long> newAssignee = getEmployeeForAssigningTo(newTicket.facilityId(), ASSIGNMENT_WINDOW_HOURS);
            long assigneeId = newAssignee.orElseThrow(() -> new ValidationException("ticket.noAvailableEmployee"));
            int rows = ticketDao.assignTo(ticketId, assigneeId);
            if (rows != 1) {
                throw new IllegalStateException("Asignar el ticket " + ticketId + " modificó " + rows + " filas en vez de 1");
            }
            ticketEventDao.newAssigned(new NewAssignedEventDto(ticketId, null, ticket.status(), null, assigneeId));
            logger.info("Assigned ticket with ID: {} to employee with ID: {}", ticketId, assigneeId);
        }
        return ticketId;
    }

    @Override
    @Transactional(rollbackFor = ValidationException.class)
    public void reassignOpenTicketsOf(long employeeId) throws ValidationException {
        logger.info("Reassigning open tickets of employee with ID: {}", employeeId);

        for (TicketDto ticket : ticketDao.fetchOpenAssignedTo(employeeId)) {
            long newAssigneeId = getEmployeeForAssigningTo(ticket.facilityId(), REASSIGNMENT_WINDOW_HOURS)
                    .orElseThrow(() -> new ValidationException("ticket.noAvailableEmployee"));
            int rows = ticketDao.assignTo(ticket.id(), newAssigneeId);
            if (rows != 1) {
                throw new IllegalStateException("Reasignar el ticket " + ticket.id() + " modificó " + rows + " filas en vez de 1");
            }
            ticketEventDao.newAssigned(new NewAssignedEventDto(ticket.id(), null, ticket.status(), employeeId, newAssigneeId));
            logger.info("Reassigned ticket with ID: {} from employee {} to employee {}", ticket.id(), employeeId, newAssigneeId);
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
    public TicketDetailDto getEventsFromTicket(long employeeId, long ticketId) throws NotFoundException {
        logger.info("Employee with ID: {} fetching detail of ticket with ID: {}", employeeId, ticketId);
        TicketDto ticket = getVisibleTicket(employeeId, ticketId); // Asegurar que existe y employee tiene permisos
        List<TicketEventDto> events = ticketEventDao.getLinkedTo(ticketId);

        return new TicketDetailDto(ticket, events, getUsersInEvents(events));
    }

    @Override
    public void comment(long employeeId, long ticketId, String comment)
            throws NotFoundException, ValidationException {
        logger.info("Employee with ID: {} commenting on ticket with ID: {}", employeeId, ticketId);

        if (comment == null || comment.isBlank()) {
            throw new ValidationException("ticket.commentRequired");
        }

        TicketDto dto = getVisibleTicket(employeeId, ticketId);

        boolean isEmployeeTheCreator = ticketEventDao.getCreationEvent(ticketId)
                .map(t -> Long.valueOf(employeeId).equals(t.actorId()))
                .orElse(false);

        if (dto.status().equals(TicketStatus.PENDING_RESPONSE) && isEmployeeTheCreator) {
            ticketEventDao.newCommented(new NewCommentedEventDto(ticketId, employeeId, dto.status(), TicketStatus.ASSIGNED, comment));
            ticketDao.changeStatus(ticketId, TicketStatus.ASSIGNED);
            logger.info("Creator answered ticket with ID: {}, status changed from {} to {}",
                    ticketId, TicketStatus.PENDING_RESPONSE, TicketStatus.ASSIGNED);
        } else {
            ticketEventDao.newCommented(new NewCommentedEventDto(ticketId, employeeId, dto.status(), dto.status(), comment));
        }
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

    private Optional<Long> getEmployeeForAssigningTo(long facilityId, int windowHours) {
        List<Long> workerIds = userDao.getWorkingOnFacilityOrderedByOpenedTickets(facilityId).stream()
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

        return workerIds.stream()
                .filter(workingInWindow::contains)
                .findFirst();
    }
}
