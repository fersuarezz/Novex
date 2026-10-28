package giis.ips.service.facility;

import giis.ips.domain.model.facility.timeline.FacilityTimeline;

import java.time.LocalDate;

public interface FacilityTimelineService {

    /**
     * Calendario de la semana a la que pertenece la fecha, con todo lo que ocupa la instalación.
     */
    FacilityTimeline getWeek(long facilityId, LocalDate date);
}
