package giis.ips.service.ticket;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService{
    private final TicketDao ticketDao;
    private final TicketEventDao ticketEventDao;

    @Override
    @Transactional
    public long report(long employeeId, TicketType type, long facilityId, String description, Long poolMeasurementId) {
        Optional<TicketDto> existingTicket = ticketDao.findIfAlreadyReported(type, facilityId);
        long ticketId;
        TicketDto ticket;

        if (existingTicket.isEmpty()) {
            ticketId = ticketDao.create(type, facilityId);
            ticketEventDao.newCreated(ticketId, employeeId, description, poolMeasurementId);
            ticket = ticketDao.fetchTicket(ticketId).get();

        } else {
            ticket = existingTicket.get();
            ticketId = ticket.id();
            ticketEventDao.newReported(ticketId, employeeId, existingTicket.get().status(), description, poolMeasurementId);
        }

        //TODO asignar empleado. Depende del DAO de Mateo
        //long newAssignee;
        //ticketDao.assignTo(ticketId, newAssignee);
        //ticketEventDao.newAssigned(ticketId, employeeId, ticket.status(), ticket.assigneeId(), newAssignee);
        return ticketId;
    }

    @Override
    public List<TicketDto> getTicketsVisibleTo(long employeeId) {
        return ticketDao.fetchVisibleTo(employeeId);
    }

    @Override
    public List<TicketEventDto> getEventsFromTicket(long ticketId) {
        return ticketEventDao.getLinkedTo(ticketId);
    }

    @Override
    public void comment(long ticketId, long employeeId, String comment) throws NotFoundException {
        Optional<TicketDto> ticket = ticketDao.fetchTicket(ticketId);
        if (ticket.isEmpty()){
            throw new NotFoundException("ticket not found");
        }

        TicketDto dto = ticket.get();
        TicketStatus status = dto.status().equals(TicketStatus.PENDING_RESPONSE) ? TicketStatus.ASSIGNED : TicketStatus.PENDING_RESPONSE;

        ticketEventDao.newCommented(ticketId, employeeId, dto.status(), status, comment);
    }
}
