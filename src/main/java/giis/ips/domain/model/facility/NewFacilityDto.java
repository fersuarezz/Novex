package giis.ips.domain.model.facility;

import jakarta.annotation.Nullable;

/**
 * Datos para dar de alta una instalación. El equipo de mantenimiento se le asigna al crear el equipo.
 *
 * @param type        nombre de uno de los tipos de instalación existentes
 * @param capacity    aforo (máximo)
 * @param minCapacity aforo mínimo de una reserva en grupo; solo en los tipos de uso colectivo, null para el de
 *                    por defecto ({@link FacilityDto#DEFAULT_MIN_CAPACITY})
 */
public record NewFacilityDto(
        String name,
        String type,
        int capacity,
        @Nullable Integer minCapacity
) {
    public NewFacilityDto(String name, String type, int capacity) {
        this(name, type, capacity, null);
    }
}
