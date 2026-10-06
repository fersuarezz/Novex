package giis.ips.service.ticket;

import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.event.TicketEventDto;

import java.util.List;

public interface TicketEventDao {
    long newCreated(long ticketId, long actorId, String comment, Long poolMeasurementId);
    long newReported(long ticketId, long actorId, TicketStatus status, String comment, Long poolMeasurementId);
    List<TicketEventDto> getLinkedTo(long ticketId);
}
