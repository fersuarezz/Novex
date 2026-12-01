package giis.ips.domain.model.audit.summary;

import java.util.List;
import java.util.function.ToLongFunction;

/**
 * Órdenes de reparación en un rango: el total y sus desgloses.
 */
public record RepairSummaryDto(
        RepairStatsDto total,
        List<RepairStatsDto> byFacility,
        List<RepairStatsDto> byEmployee
) {
    public RepairSummaryDto {
        byFacility = List.copyOf(byFacility);
        byEmployee = List.copyOf(byEmployee);
    }

    /** Con el total sumado por instalaciones: toda orden es de una. */
    public static RepairSummaryDto of(List<RepairStatsDto> byFacility, List<RepairStatsDto> byEmployee) {
        return new RepairSummaryDto(new RepairStatsDto(null, "",
                sum(byFacility, RepairStatsDto::opened),
                sum(byFacility, RepairStatsDto::estimatedHours),
                sum(byFacility, RepairStatsDto::finished),
                sum(byFacility, RepairStatsDto::cancelledBookings)),
                byFacility, byEmployee);
    }

    private static long sum(List<RepairStatsDto> rows, ToLongFunction<RepairStatsDto> figure) {
        return rows.stream().mapToLong(figure).sum();
    }
}
