package giis.ips.controller.course;

import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.course.CourseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;

/**
 * Página de cursos del cliente: los suyos y los que puede pedir. Inscribirse y darse de baja se hacen contra
 * {@link CourseSubscriptionRestController}.
 */
@Controller
@RequestMapping("/my-courses")
@RequiresRole(Role.CLIENT)
public class ClientCourseController {

    private final CourseService courseService;
    private final ProfileSession profileSession;
    private final Clock clock;

    public ClientCourseController(CourseService courseService, ProfileSession profileSession, Clock clock) {
        this.courseService = courseService;
        this.profileSession = profileSession;
        this.clock = clock;
    }

    @GetMapping
    public String show(Model model) {
        long clientId = profileSession.getCurrentUser().orElseThrow().id();
        model.addAttribute("mine", courseService.listMine(clientId));
        model.addAttribute("available", courseService.listAvailableFor(clientId));
        model.addAttribute("today", LocalDate.now(clock));
        return "courses/mine";
    }

    @ModelAttribute("days")
    public EnumSet<DayOfWeek> days() {
        return EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
    }
}
