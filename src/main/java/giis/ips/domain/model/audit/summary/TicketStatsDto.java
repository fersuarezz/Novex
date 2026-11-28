package giis.ips.domain.model.audit.summary;

import jakarta.annotation.Nullable;

import java.time.Duration;

/**
 * Incidencias de un grupo (un tipo, una instalación, un empleado o todas) en un rango.
 *
 * @param id                 de la instalación o del empleado; nulo en los demás grupos
 * @param name               nombre de la instalación o del empleado, o clave del tipo
 * @param opened             abiertas dentro del rango
 * @param closed             cerradas dentro del rango
 * @param pending            sin resolver a día de hoy de las abiertas hasta el final del rango
 * @param averageResolution  media de las cerradas en el rango, desde su primer evento; nula si no hay ninguna
 */
public record TicketStatsDto(
        @Nullable Long id,
        String name,
        long opened,
        long closed,
        long pending,
        @Nullable Duration averageResolution
) {
    /** Horas de la media, para mostrarla con decimales. Nula si no hay ninguna cerrada. */
    @Nullable
    public java.math.BigDecimal averageHours() {
        return averageResolution == null ? null
                : java.math.BigDecimal.valueOf(averageResolution.toMinutes())
                        .divide(java.math.BigDecimal.valueOf(60), 1, java.math.RoundingMode.HALF_UP);
    }
}
