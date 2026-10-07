package giis.ips.service.ticket;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventDto;

import java.util.List;

public interface TicketService {
    long report(long employeeId, TicketType type, long facilityId, String description, Long poolMeasurementId);
    List<TicketDto> getTicketsVisibleTo(long employeeId);
    List<TicketEventDto> getEventsFromTicket(long ticketId);
    void comment(long ticketId, long employeeId, String comment) throws NotFoundException;
}
