package giis.ips.domain.model.repair;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * Orden de reparación de una incidencia. Bloquea la instalación desde {@code startsAt} hasta {@code expectedEndAt},
 * calculado en tiempo hábil, salvo que se cierre a mano antes.
 *
 * @param openedAt       cuándo la abrió el empleado
 * @param estimatedHours horas hábiles estimadas (solo cuenta el horario del club)
 * @param closedAt       cuándo se cerró a mano, o null si no se ha cerrado
 */
public record RepairOrderDto(
        long id,
        long ticketId,
        long facilityId,
        @Nullable Long openedBy,
        String actions,
        int estimatedHours,
        LocalDateTime openedAt,
        LocalDateTime startsAt,
        LocalDateTime expectedEndAt,
        @Nullable LocalDateTime closedAt,
        @Nullable Long closedBy
) {

    /**
     * Fin real del bloqueo: el cierre manual si fue antes de la estimación; si no, la estimación.
     */
    public LocalDateTime endsAt() {
        return closedAt != null && closedAt.isBefore(expectedEndAt) ? closedAt : expectedEndAt;
    }

    /**
     * Ya ha empezado y aún no ha terminado: la incidencia está "En reparación".
     */
    public boolean isInProgress(LocalDateTime now) {
        return !startsAt.isAfter(now) && endsAt().isAfter(now);
    }

    /**
     * Programada para más adelante.
     */
    public boolean isScheduled(LocalDateTime now) {
        return startsAt.isAfter(now) && endsAt().isAfter(now);
    }
}
