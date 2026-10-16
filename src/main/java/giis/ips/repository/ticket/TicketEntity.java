package giis.ips.repository.ticket;

import java.time.LocalDate;
import java.time.LocalDateTime;

record TicketEntity(
        long id,
        String type,
        String status,
        LocalDate openedOn,
        LocalDateTime closedAt,
        long facilityId,
        Long assigneeId
) {}
