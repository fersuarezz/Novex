package giis.ips.domain.model.facility;

/**
 * Datos para dar de alta una instalación. El equipo de mantenimiento se le asigna al crear el equipo.
 *
 * @param type nombre de uno de los tipos de instalación existentes
 */
public record NewFacilityDto(
        String name,
        String type,
        int capacity
) {
}
