package giis.ips.service.facility;

import giis.ips.domain.model.facility.timeline.TimelineSlot;

import java.time.LocalDate;
import java.util.List;

/**
 * Algo que ocupa una instalación y debe verse en su calendario. Cada implementación que sea un bean de Spring
 * se incorpora sola al calendario: para mostrar las reservas basta con añadir una.
 */
public interface FacilityOccupancySource {

    /**
     * Franjas ocupadas de la instalación entre las dos fechas, ambas incluidas.
     *
     * @param forAdmin si quien mira es administrador: solo él ve datos personales, como quién reserva
     */
    List<TimelineSlot> slots(long facilityId, LocalDate from, LocalDate to, boolean forAdmin);
}
