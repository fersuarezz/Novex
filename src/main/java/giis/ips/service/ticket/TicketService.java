package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;

import java.util.List;

public interface TicketService {
    long report(long employeeId, NewTicketDto newTicket) throws ValidationException;
    List<TicketDto> getTicketsVisibleTo(long employeeId);
    TicketDetailDto getEventsFromTicket(long employeeId, long ticketId) throws NotFoundException;
    void comment(long employeeId, long ticketId, String comment) throws NotFoundException, ValidationException;
    void close(long employeeId, long ticketId, String comment) throws ForbiddenException, NotFoundException, ValidationException;
    void requestInfo(long employeeId, long ticketId, String comment) throws ForbiddenException, NotFoundException, ValidationException;
    void reassignOpenTicketsOf(long employeeId) throws ValidationException;
}
