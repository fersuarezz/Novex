package giis.ips.service.ticket;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;

import java.util.List;
import java.util.Optional;

public interface TicketDao {
    Optional<TicketDto> findIfAlreadyReported(TicketType type, long facilityId);
    Optional<TicketDto> findByPoolMeasurement(long poolMeasurementId);
    long create(TicketType type, long facilityId);
    List<TicketDto> fetchTicketsCreatedReportedOrAssignedTo(long employeeId);
    List<TicketDto> fetchAllTickets();
    Optional<TicketDto> fetchTicketIfCreatedReportedOrAssignedTo(long employeeId, long ticketId);
    Optional<TicketDto> fetchTicket(long ticketId);
    int assignTo(long ticketId, long employeeId);
    void changeStatus(long ticketId, TicketStatus ticketStatus) throws NotFoundException;
}
