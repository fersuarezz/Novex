package giis.ips.service.ticket;

import giis.ips.domain.model.ticket.event.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TicketEventDao {
    long newCreated(NewCreatedEventDto event);
    long newReported(NewReportedEventDto event);
    long newCommented(NewCommentedEventDto event);
    long newAssigned(NewAssignedEventDto event);
    long newUnassigned(NewUnassignedEventDto event);
    long newClosed(NewClosedEventDto event);
    long newInfoRequested(NewInfoRequestedEventDto event);
    long newInfoAnswered(NewInfoAnsweredEventDto event);
    long newStatusChanged(NewStatusChangedEventDto event);
    long newRepairOpened(NewRepairOpenedEventDto event);
    long newRepairExtended(NewRepairExtendedEventDto event);
    long newRepairClosed(NewRepairClosedEventDto event);
    List<TicketEventDto> getLinkedTo(long ticketId);
    Optional<TicketEventDto> getCreationEvent(long ticketId);
    boolean isReporter(long ticketId, long employeeId);
    Set<Long> fetchTicketIdsReportedBy(long employeeId);
}
