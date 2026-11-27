package giis.ips.domain.model.audit.summary;

import giis.ips.domain.model.dashboard.DateRange;

import java.util.List;

/**
 * Resúmenes para facilitar el análisis del auditor en un rango de días: actividad económica, incidencias, uso de las
 * instalaciones y reparaciones.
 */
public record AuditSummaryDto(
        DateRange range,
        EconomicSummaryDto economic,
        TicketSummaryDto incidents,
        List<FacilityOccupancyDto> usage,
        RepairSummaryDto repairs
) {
    public AuditSummaryDto {
        usage = List.copyOf(usage);
    }
}
