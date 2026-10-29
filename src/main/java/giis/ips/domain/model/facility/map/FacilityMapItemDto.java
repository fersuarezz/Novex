package giis.ips.domain.model.facility.map;

import giis.ips.domain.model.event.EventDto;

import java.util.List;

public record FacilityMapItemDto(
        FacilityMapDto facility,
        FacilityStatus status,
        List<EventDto> todayCourses,
        boolean hasReservation
) {
}
