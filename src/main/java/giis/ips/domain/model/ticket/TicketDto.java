package giis.ips.domain.model.ticket;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TicketDto(
        long id,
        TicketType type,
        TicketStatus status,
        LocalDate openedOn,
        LocalDateTime closedAt,
        long facilityId,
        Long assigneeId
) {}
