package giis.ips.controller.course;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.course.CourseService;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cursos desde el punto de vista del cliente: los suyos y los que puede pedir.
 */
@Controller
@RequestMapping("/my-courses")
@RequiresRole(Role.CLIENT)
public class ClientCourseController {

    private static final String REDIRECT = "redirect:/my-courses";

    private final CourseService courseService;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;
    private final Clock clock;

    public ClientCourseController(CourseService courseService, ProfileSession profileSession,
                                  MessageSource messageSource, Clock clock) {
        this.courseService = courseService;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
        this.clock = clock;
    }

    @GetMapping
    public String show(Model model) {
        List<ClientCourseDto> mine = courseService.listMine(currentClientId());
        Set<Long> mineIds = mine.stream().map(m -> m.course().id()).collect(Collectors.toSet());
        List<CourseDto> available = courseService.listOpenCourses().stream()
                .filter(course -> !mineIds.contains(course.id()))
                .toList();

        model.addAttribute("mine", mine);
        model.addAttribute("available", available);
        model.addAttribute("today", LocalDate.now(clock));
        return "courses/mine";
    }

    @PostMapping("/{courseId}/enroll")
    public String enroll(@PathVariable long courseId, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            SubscriptionStatus status = courseService.enroll(courseId, currentClientId());
            redirectAttributes.addFlashAttribute("mensajeOk",
                    messageSource.getMessage("course.enrolled." + status, null, locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("error",
                    messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale));
        }
        return REDIRECT;
    }

    @PostMapping("/{courseId}/unsubscribe")
    public String unsubscribe(@PathVariable long courseId, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            courseService.unsubscribe(courseId, currentClientId());
            redirectAttributes.addFlashAttribute("mensajeOk",
                    messageSource.getMessage("course.unsubscribed", null, locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("error",
                    messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale));
        }
        return REDIRECT;
    }

    @ModelAttribute("days")
    public EnumSet<DayOfWeek> days() {
        return EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
    }

    private long currentClientId() {
        return profileSession.getCurrentUser().orElseThrow().id();
    }
}
