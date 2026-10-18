package giis.ips.domain.model.ticket;

import jakarta.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TicketDto(
        long id,
        TicketType type,
        TicketStatus status,
        LocalDate openedOn,
        @Nullable LocalDateTime closedAt,
        long facilityId,
        @Nullable Long assigneeId
) {}
