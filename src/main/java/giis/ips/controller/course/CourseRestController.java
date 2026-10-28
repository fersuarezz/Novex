package giis.ips.controller.course;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.course.CourseService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

@RestController
@RequestMapping("/api/courses")
@RequiresRole(Role.ADMIN)
public class CourseRestController {

    private final CourseService courseService;

    public CourseRestController(CourseService courseService) {
        this.courseService = courseService;
    }

    /**
     * Plazas máximas que puede tener un curso con ese horario en la instalación; el formulario de alta lo
     * consulta según se rellena.
     */
    @GetMapping("/available-seats")
    public SeatAvailability availableSeats(
            @RequestParam long facilityId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam int durationMin,
            @RequestParam Set<DayOfWeek> days
    ) throws ApplicationException {
        return courseService.availableSeats(facilityId,
                new CourseSchedule(startDate, endDate, startTime, durationMin, days));
    }
}
