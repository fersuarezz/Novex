package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventDto;

import java.util.List;

public interface TicketService {
    long report(long employeeId, TicketType type, long facilityId, String description, Long poolMeasurementId) throws ValidationException;
    List<TicketDto> getTicketsVisibleTo(long employeeId);
    List<TicketEventDto> getEventsFromTicket(long employeeId, long ticketId) throws ForbiddenException, NotFoundException;
    void comment(long employeeId, long ticketId, String comment) throws NotFoundException, ForbiddenException, ValidationException;
}
