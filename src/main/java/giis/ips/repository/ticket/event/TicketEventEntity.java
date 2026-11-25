package giis.ips.repository.ticket.event;

import java.time.LocalDateTime;

record TicketEventEntity(
        long id,
        String type,
        String fromStatus,
        String toStatus,
        String comment,
        LocalDateTime createdAt,
        long ticketId,
        Long actorId,
        Long previousAssigneeId,
        Long newAssigneeId,
        Long poolMeasurementId,
        LocalDateTime repairStartsAt,
        LocalDateTime repairEndsAt,
        Integer repairHours
) {}
