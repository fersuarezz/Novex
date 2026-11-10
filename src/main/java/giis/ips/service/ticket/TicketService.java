package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketFilter;
import giis.ips.domain.model.ticket.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TicketService {
    long report(long employeeId, NewTicketDto newTicket) throws ValidationException;
    List<TicketDto> getTicketsVisibleTo(long employeeId);
    Page<TicketDto> getTicketsPageVisibleTo(long employeeId, TicketFilter filter, Pageable pageable);
    TicketDetailDto getEventsFromTicket(long employeeId, long ticketId) throws NotFoundException;
    void comment(long employeeId, long ticketId, String comment) throws NotFoundException, ValidationException;
    void close(long employeeId, long ticketId, String comment) throws ForbiddenException, NotFoundException, ValidationException;
    void requestInfo(long employeeId, long ticketId, String comment) throws ForbiddenException, NotFoundException, ValidationException;
    void reassignOpenTicketsOf(long employeeId) throws ValidationException;
    void adminReassign(long adminId, long ticketId, Long newAssigneeId) throws ForbiddenException, NotFoundException, ValidationException;
    void adminChangeStatus(long adminId, long ticketId, TicketStatus newStatus) throws ForbiddenException, NotFoundException, ValidationException;
}
