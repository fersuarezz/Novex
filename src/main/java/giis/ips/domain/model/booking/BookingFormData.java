package giis.ips.domain.model.booking;

import giis.ips.domain.model.facility.FacilityDto;

import java.util.List;
import java.util.Map;

/**
 * Lo que necesita el formulario de reserva de un socio.
 *
 * @param facilities instalaciones que se pueden reservar
 * @param passes     usos que le quedan al socio, sumando sus bonos, por tipo de instalación
 */
public record BookingFormData(List<FacilityDto> facilities, Map<String, Integer> passes) {
}
