package giis.ips.domain.model.audit.summary;

import giis.ips.domain.model.facility.BookType;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Uso de una instalación reservable en un rango, contando solo las reservas no canceladas.
 *
 * @param uses           reservas (en grupo, una por socio)
 * @param bookedHours    horas con alguna reserva, vayan uno o varios socios
 * @param occupancy      porcentaje de las horas que abre el club con alguna reserva; nulo si el club no abrió
 */
public record FacilityOccupancyDto(
        long facilityId,
        String name,
        String type,
        BookType bookType,
        int capacity,
        long uses,
        long bookedHours,
        @Nullable BigDecimal occupancy
) {
}
