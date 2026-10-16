package giis.ips.service.ticket;

import giis.ips.domain.model.ticket.event.NewAssignedEventDto;
import giis.ips.domain.model.ticket.event.NewCommentedEventDto;
import giis.ips.domain.model.ticket.event.NewCreatedEventDto;
import giis.ips.domain.model.ticket.event.NewReportedEventDto;
import giis.ips.domain.model.ticket.event.TicketEventDto;

import java.util.List;
import java.util.Optional;

public interface TicketEventDao {
    long newCreated(NewCreatedEventDto event);
    long newReported(NewReportedEventDto event);
    long newCommented(NewCommentedEventDto event);
    long newAssigned(NewAssignedEventDto event);
    List<TicketEventDto> getLinkedTo(long ticketId);
    Optional<TicketEventDto> getCreationEvent(long ticketId);
}
