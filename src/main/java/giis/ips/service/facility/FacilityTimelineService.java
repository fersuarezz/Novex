package giis.ips.service.facility;

import giis.ips.domain.model.facility.timeline.FacilityTimeline;

import java.time.LocalDate;

public interface FacilityTimelineService {

    /**
     * Calendario de la semana a la que pertenece la fecha, con todo lo que ocupa la instalación.
     *
     * @param forAdmin si quien mira es administrador: solo él ve datos personales, como quién reserva
     */
    FacilityTimeline getWeek(long facilityId, LocalDate date, boolean forAdmin);
}
