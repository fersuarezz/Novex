package giis.ips.domain.model.audit.summary;

import java.util.List;

/**
 * Incidencias en un rango: el total y sus desgloses. En las reparaciones (solo las de mantenimiento) el desglose por
 * tipo tiene una única fila.
 */
public record TicketSummaryDto(
        TicketStatsDto total,
        List<TicketStatsDto> byType,
        List<TicketStatsDto> byFacility,
        List<TicketStatsDto> byEmployee
) {
    public TicketSummaryDto {
        byType = List.copyOf(byType);
        byFacility = List.copyOf(byFacility);
        byEmployee = List.copyOf(byEmployee);
    }
}
