package giis.ips.service.course;

import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import giis.ips.service.facility.FacilityOccupancySource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Las sesiones de los cursos de la instalación.
 */
@Component
@RequiredArgsConstructor
public class CourseOccupancySource implements FacilityOccupancySource {

    private final CourseService courseService;

    @Override
    public List<TimelineSlot> slots(long facilityId, LocalDate from, LocalDate to, boolean forAdmin) {
        return courseService.listCoursesByFacility(facilityId).stream()
                .flatMap(course -> course.schedule().sessionDates()
                        .filter(date -> !date.isBefore(from) && !date.isAfter(to))
                        .map(date -> toSlot(course, date)))
                .toList();
    }

    private static TimelineSlot toSlot(CourseDto course, LocalDate date) {
        return new TimelineSlot(SlotKind.COURSE, course.name(), course.instructorName(), date,
                course.schedule().startTime(), course.schedule().endTime(), course.capacity());
    }
}
