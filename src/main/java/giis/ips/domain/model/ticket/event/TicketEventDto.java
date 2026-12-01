package giis.ips.domain.model.ticket.event;

import giis.ips.domain.model.ticket.TicketStatus;
import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * @param repairStartsAt inicio de la orden de reparación (solo en los eventos de reparación)
 * @param repairEndsAt   fin estimado de la orden en ese momento (solo en los eventos de reparación)
 * @param repairHours    horas hábiles estimadas de la orden en ese momento (solo al abrirla o ampliarla)
 */
public record TicketEventDto(
        long id,
        TicketEventType type,
        @Nullable TicketStatus from,
        @Nullable TicketStatus to,
        @Nullable String comment,
        LocalDateTime createdAt,
        long ticketId,
        @Nullable Long actorId,
        @Nullable Long previousAssigneeId,
        @Nullable Long newAssigneeId,
        @Nullable Long poolMeasurementId,
        @Nullable LocalDateTime repairStartsAt,
        @Nullable LocalDateTime repairEndsAt,
        @Nullable Integer repairHours
) {}
