package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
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

import java.time.LocalDate;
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

    private final TicketDao ticketDao;
    private final TicketEventDao ticketEventDao;
    private final UserDao userDao;
    private final FacilityDao facilityDao;
    private final PoolMeasurementDao poolDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceDao;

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
                || facilityDao.getAll().stream().noneMatch(f -> f.id() == newTicket.facilityId())) {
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
            ticketEventDao.newCreated(ticketId, employeeId, newTicket.description(), newTicket.poolMeasurementId());
            ticket = ticketDao.fetchTicket(ticketId).orElseThrow(() -> new IllegalStateException("Ticket " + ticketId + " recién creado no encontrado"));
            logger.info("Created new ticket with ID: {}", ticketId);

        } else {
            ticket = existingTicket.orElseThrow(() -> new IllegalArgumentException("Ticket recién comprobado que existe no encontrado"));
            ticketId = ticket.id();
            ticketEventDao.newReported(ticketId, employeeId, ticket.status(), newTicket.description(), newTicket.poolMeasurementId());
            logger.info("Ticket already reported today, added report to existing ticket with ID: {}", ticketId);
        }

        if (ticket.assigneeId() == null) {
            Optional<Long> newAssignee = getEmployeeForAssigningTo(newTicket.facilityId());
            if (newAssignee.isPresent()) {
                long assigneeId = newAssignee.get();
                int rows = ticketDao.assignTo(ticketId, assigneeId);
                if (rows != 1) {
                    throw new IllegalStateException("Asignar el ticket " + ticketId + " modificó " + rows + " filas en vez de 1");
                }
                ticketEventDao.newAssigned(ticketId, null, ticket.status(), null, assigneeId); // null = sistema
                logger.info("Assigned ticket with ID: {} to employee with ID: {}", ticketId, assigneeId);
            } else {
                logger.error("No employee working on facility with ID: {}, ticket with ID: {} left unassigned",
                        newTicket.facilityId(), ticketId);
            }
        }
        return ticketId;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketDto> getTicketsVisibleTo(long employeeId) {
        logger.info("Fetching tickets visible to employee with ID: {}", employeeId);
        return ticketDao.fetchVisibleTo(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketDetailDto getEventsFromTicket(long employeeId, long ticketId) throws ForbiddenException, NotFoundException {
        logger.info("Employee with ID: {} fetching detail of ticket with ID: {}", employeeId, ticketId);
        TicketDto ticket = getVisibleTicket(employeeId, ticketId); // Asegurar que existe y employee tiene permisos
        List<TicketEventDto> events = ticketEventDao.getLinkedTo(ticketId);

        return new TicketDetailDto(ticket, events, getUsersInEvents(events));
    }

    @Override
    public void comment(long employeeId, long ticketId, String comment)
            throws NotFoundException, ForbiddenException, ValidationException {
        logger.info("Employee with ID: {} commenting on ticket with ID: {}", employeeId, ticketId);

        if (comment == null || comment.isBlank()) {
            throw new ValidationException("ticket.commentRequired");
        }

        TicketDto dto = getVisibleTicket(employeeId, ticketId);

        boolean isEmployeeTheCreator = ticketEventDao.getCreationEvent(ticketId)
                .map(t -> Long.valueOf(employeeId).equals(t.actorId()))
                .orElse(false);

        if (dto.status().equals(TicketStatus.PENDING_RESPONSE) && isEmployeeTheCreator) {
            ticketEventDao.newCommented(ticketId, employeeId, dto.status(), TicketStatus.ASSIGNED, comment);
            ticketDao.changeStatus(ticketId, TicketStatus.ASSIGNED);
            logger.info("Creator answered ticket with ID: {}, status changed from {} to {}",
                    ticketId, TicketStatus.PENDING_RESPONSE, TicketStatus.ASSIGNED);
        } else {
            ticketEventDao.newCommented(ticketId, employeeId, dto.status(), dto.status(), comment);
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

    private TicketDto getVisibleTicket(long employeeId, long ticketId) throws NotFoundException, ForbiddenException {
        Optional<TicketDto> ticket = ticketDao.fetchTicket(ticketId);
        if (ticket.isEmpty()){
            throw new NotFoundException("notFound", ticketId);
        }

        if (ticketDao.fetchVisibleTo(employeeId)
                .stream()
                .noneMatch(t -> t.id() == ticketId)
        ){
            throw new ForbiddenException("forbidden");
        }

        return ticket.orElseThrow(() -> new IllegalArgumentException("Ticket " + ticketId + " recién comprobado que existe no encontrado"));
    }

    private Optional<Long> getEmployeeForAssigningTo(long facilityId) {
        LocalDate today = LocalDate.now();

        List<Long> workerIds = userDao.getWorkingOnFacilityOrderedByOpenedTickets(facilityId).stream()
                .map(UserDto::id)
                .toList();

        Set<Long> workingTodayOrTomorrow = Stream.of(today, today.plusDays(1))
                .flatMap(day -> workdayDao.getActiveOn(workerIds, day).stream()
                        .filter(w -> w.activeDays().contains(day.getDayOfWeek()))
                        .map(WorkdayDto::userId)
                        .filter(userId -> !absenceDao.hasApprovedCovering(userId, day)))
                .collect(Collectors.toSet());

        return workerIds.stream()
                .filter(workingTodayOrTomorrow::contains)
                .findFirst();
    }
}
