package giis.ips.domain.model.audit.summary;

import jakarta.annotation.Nullable;

/**
 * Órdenes de reparación de un grupo (una instalación, el empleado que las abrió o todas) en un rango.
 *
 * @param id                de la instalación o del empleado; nulo en el total
 * @param name              nombre de la instalación o del empleado
 * @param opened            abiertas dentro del rango
 * @param estimatedHours    horas hábiles estimadas de las abiertas en el rango, con sus ampliaciones
 * @param finished          terminadas dentro del rango, al llegar a su fin estimado o cerradas antes a mano
 * @param cancelledBookings reservas canceladas en el rango por una reparación; no se reparten por empleado
 */
public record RepairStatsDto(
        @Nullable Long id,
        String name,
        long opened,
        long estimatedHours,
        long finished,
        long cancelledBookings
) {
}
