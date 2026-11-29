package giis.ips.service.ticket;

import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;

import java.util.List;
import java.util.Optional;

public interface TicketDao {
    Optional<TicketDto> findIfAlreadyReported(TicketType type, long facilityId);
    Optional<TicketDto> findByPoolMeasurement(long poolMeasurementId);
    List<TicketDto> fetchTicketsCreatedReportedOrAssignedTo(long employeeId);
    List<TicketDto> fetchAllTickets();
    List<TicketDto> fetchOpenAssignedTo(long employeeId);
    Optional<TicketDto> fetchTicketIfCreatedReportedOrAssignedTo(long employeeId, long ticketId);
    Optional<TicketDto> fetchTicket(long ticketId);

    long create(TicketType type, long facilityId);

    /** Si la instalación tiene alguna incidencia de ese tipo sin cerrar, sea del día que sea. */
    boolean hasOpen(TicketType type, long facilityId);

    int assignTo(long ticketId, long employeeId);
    int unAssign(long ticketId);
    boolean isAssignedTo(long ticketId, long employeeId);
    int changeStatus(long ticketId, TicketStatus ticketStatus);
}
