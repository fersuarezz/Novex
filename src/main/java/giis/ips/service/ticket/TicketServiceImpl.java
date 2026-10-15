package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.pool.PoolMeasurementDao;
import giis.ips.service.user.UserDao;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional
public class TicketServiceImpl implements TicketService{
    private final TicketDao ticketDao;
    private final TicketEventDao ticketEventDao;
    private final UserDao userDao;
    private final FacilityDao facilityDao;
    private final PoolMeasurementDao poolDao;

    @Override
    @Retryable(includes = DuplicateKeyException.class, maxRetries = 1)
    public long report(long employeeId, NewTicketDto newTicket) throws ValidationException {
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

        } else {
            ticket = existingTicket.orElseThrow(() -> new IllegalArgumentException("Ticket recién comprobado que existe no encontrado"));
            ticketId = ticket.id();
            ticketEventDao.newReported(ticketId, employeeId, ticket.status(), newTicket.description(), newTicket.poolMeasurementId());
        }

        if (ticket.assigneeId() == null) {
            Optional<UserDto> newAssignee = userDao.getWorkerWorkingOnFacilityWithLessAssignments(newTicket.facilityId(), LocalDateTime.now());
            if (newAssignee.isPresent()) {
                long assigneeId = newAssignee.get().id();
                try {
                    ticketDao.assignTo(ticketId, assigneeId);
                } catch (NotFoundException e) {
                    throw new IllegalStateException("Ticket " + ticketId + " no existe dentro de su propia transacción", e);
                }
                ticketEventDao.newAssigned(ticketId, null, ticket.status(), null, assigneeId); // null = sistema
            }
        }
        return ticketId;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketDto> getTicketsVisibleTo(long employeeId) {
        return ticketDao.fetchVisibleTo(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketEventDto> getEventsFromTicket(long employeeId, long ticketId) throws ForbiddenException, NotFoundException {
        getVisibleTicket(employeeId, ticketId); // Asegurar que existe y employee tiene permisos

        return ticketEventDao.getLinkedTo(ticketId);
    }

    @Override
    public void comment(long employeeId, long ticketId, String comment)
            throws NotFoundException, ForbiddenException, ValidationException {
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
        } else {
            ticketEventDao.newCommented(ticketId, employeeId, dto.status(), dto.status(), comment);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> listFacilities() {
        return facilityDao.getAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, UserDto> getUsersInEvents(List<TicketEventDto> events) {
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
}
