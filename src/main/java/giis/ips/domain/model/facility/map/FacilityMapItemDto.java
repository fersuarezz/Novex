package giis.ips.domain.model.facility.map;

import giis.ips.domain.model.course.Course;

import java.util.List;

public record FacilityMapItemDto(
        FacilityMapDto facility,
        FacilityStatus status,
        List<Course> todayCourses,
        List<BookedSlot> bookingsToday,
        boolean hasReservation
) {
}
