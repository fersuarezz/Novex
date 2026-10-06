package giis.ips.service.ticket;

import giis.ips.domain.model.ticket.TicketDto;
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
        Optional<TicketDto> ticket = ticketDao.findIfAlreadyReported(type, facilityId);
        long ticketId;

        if (ticket.isEmpty()) {
            ticketId = ticketDao.create(type, facilityId);
            ticketEventDao.newCreated(ticketId, employeeId, description, poolMeasurementId);
        } else {
            ticketId = ticket.get().id();
            ticketEventDao.newReported(ticketId, employeeId, ticket.get().status(), description, poolMeasurementId);
        }

        //TODO asignar empleado. Depende del DAO de Mateo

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
    public void comment(long ticketId, long employeeId, String comment) {

    }
}
