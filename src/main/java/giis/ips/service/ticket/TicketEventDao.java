package giis.ips.service.ticket;

import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.event.TicketEventDto;

import java.util.List;
import java.util.Optional;

public interface TicketEventDao {
    long newCreated(long ticketId, long actorId, String comment, Long poolMeasurementId);
    long newReported(long ticketId, long actorId, TicketStatus status, String comment, Long poolMeasurementId);
    long newCommented(long ticketId, long actorId, TicketStatus from, TicketStatus to, String comment);
    long newAssigned(long ticketId, Long actorId, TicketStatus from, Long previousAssignee, long newAssignee);
    List<TicketEventDto> getLinkedTo(long ticketId);
    Optional<TicketEventDto> getCreationEvent(long ticketId);
}
