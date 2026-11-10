package giis.ips.domain.model.ticket;

import jakarta.annotation.Nullable;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Criterios para filtrar el listado de tickets. Un campo a null no filtra por ese criterio
 */
public record TicketFilter(
        @Nullable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @Nullable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @Nullable TicketType type,
        @Nullable Long assigneeId,
        @Nullable Long reporterId
) {
    public static TicketFilter none() {
        return new TicketFilter(null, null, null, null, null);
    }
}
