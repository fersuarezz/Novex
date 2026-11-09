package giis.ips.controller.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.timeline.FacilityTimeline;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.course.CourseService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.facility.FacilityTimelineService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/facilities")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE, Role.CLIENT})
public class FacilityController {

    private final FacilityService facilityService;
    private final CourseService courseService;
    private final FacilityTimelineService timelineService;
    private final ProfileSession profileSession;
    private final Clock clock;

    public FacilityController(FacilityService facilityService, CourseService courseService,
                              FacilityTimelineService timelineService, ProfileSession profileSession, Clock clock) {
        this.facilityService = facilityService;
        this.courseService = courseService;
        this.timelineService = timelineService;
        this.profileSession = profileSession;
        this.clock = clock;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String type, Model model) throws ApplicationException {
        List<FacilityTypeDto> types = facilityService.getFacilityTypes();
        if (type != null && types.stream().noneMatch(t -> t.name().equals(type)))
            throw new ApplicationException("facility.unknownType");

        Optional<UserDto> user = profileSession.getCurrentUser();
        model.addAttribute("facilities", user
                .map(u -> facilityService.getFacilities(type, u.id()))
                .orElse(List.of()));
        model.addAttribute("selectedType", type);
        model.addAttribute("types", types);
        model.addAttribute("measurablePoolIds", user
                .map(u -> facilityService.getMeasurablePoolIds(u.id()))
                .orElse(Set.of()));
        return "facility/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable long id,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                         Model model) throws ApplicationException {
        UserDto user = profileSession.getCurrentUser().orElseThrow(() -> new ForbiddenException("forbidden"));
        model.addAttribute("facility", facilityService.getFacility(id, user.id()));
        model.addAttribute("courses", courseService.listCoursesByFacility(id));

        LocalDate today = LocalDate.now(clock);
        boolean isAdmin = profileSession.getCurrentRoles().contains(Role.ADMIN);
        FacilityTimeline timeline = timelineService.getWeek(id, week != null ? week : today, isAdmin);
        model.addAttribute("timeline", timeline);
        model.addAttribute("previousWeek", timeline.weekStart().minusWeeks(1));
        model.addAttribute("nextWeek", timeline.weekStart().plusWeeks(1));
        model.addAttribute("isCurrentWeek", timeline.weekStart().equals(FacilityTimeline.weekOf(today)));
        model.addAttribute("slotKinds", List.of(SlotKind.values()));
        model.addAttribute("today", today);
        model.addAttribute("now", LocalTime.now(clock));
        model.addAttribute("days", EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
        return "facility/detail";
    }

    @GetMapping("/{id}/measurements")
    @RequiresRole({Role.ADMIN, Role.EMPLOYEE})
    public String measurements(@PathVariable long id, Model model) throws ApplicationException {
        Optional<UserDto> user = profileSession.getCurrentUser();
        model.addAttribute("facility", facilityService.getPool(id));
        model.addAttribute("measurements", facilityService.getMeasurementHistory(id, user.orElseThrow(
                () -> new ForbiddenException("forbidden")).id())
        );
        return "facility/measurements";
    }
}
