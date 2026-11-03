package giis.ips.controller.course;

import giis.ips.controller.DateFormats;
import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.course.CreatedCourse;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.course.CourseService;
import giis.ips.service.facility.FacilityService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/courses")
@RequiresRole(Role.ADMIN)
public class CourseController {

    private static final String VIEW_LIST = "courses/index";
    private static final String VIEW_FORM = "courses/new";

    /** El curso empieza siempre en punto o y media. */
    private static final int START_TIME_STEP_MIN = 30;

    private final CourseService courseService;
    private final FacilityService facilityService;
    private final ClubHours clubHours;
    private final MessageSource messageSource;
    private final Clock clock;

    public CourseController(CourseService courseService, FacilityService facilityService, ClubHours clubHours,
                            MessageSource messageSource, Clock clock) {
        this.courseService = courseService;
        this.facilityService = facilityService;
        this.clubHours = clubHours;
        this.messageSource = messageSource;
        this.clock = clock;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("courses", courseService.listCourses());
        model.addAttribute("today", LocalDate.now(clock));
        return VIEW_LIST;
    }

    @GetMapping("/new")
    public String newCourse(@RequestParam(required = false) Long facilityId, Model model) {
        // Desde una instalación se llega con ella ya elegida; si no existe se abre el formulario vacío
        boolean knownFacility = facilityId != null
                && facilityService.listFacilities().stream().anyMatch(f -> f.id() == facilityId);
        return showForm(model, knownFacility ? CourseForm.forFacility(facilityId) : CourseForm.empty());
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("course") CourseForm form, BindingResult binding, Model model,
                         RedirectAttributes redirectAttributes, Locale locale) {
        if (binding.hasErrors()) {
            model.addAttribute("error", messageSource.getMessage("course.form.invalid", null, locale));
            return showForm(model, form);
        }
        NewCourseDto course = form.toNewCourse();
        CreatedCourse created;
        try {
            created = courseService.createCourse(course);
        } catch (ApplicationException e) {
            model.addAttribute("error", messageSource.getMessage("error." + e.getKey(), DateFormats.localize(e.getArgs(), locale), locale));
            return showForm(model, form);
        }
        redirectAttributes.addFlashAttribute("mensajeOk",
                messageSource.getMessage("course.created", new Object[]{course.name()}, locale));
        // El listado avisa en un diálogo de las reservas que ha cancelado el curso
        redirectAttributes.addFlashAttribute("cancelledBookings", created.cancelledBookings());
        return "redirect:/courses";
    }

    private String showForm(Model model, CourseForm form) {
        model.addAttribute("course", form);
        model.addAttribute("facilities", facilityService.listFacilities());
        model.addAttribute("instructors", courseService.listInstructors());
        model.addAttribute("hours", startTimes());
        model.addAttribute("openingHours", clubHours);
        return VIEW_FORM;
    }

    private List<LocalTime> startTimes() {
        List<LocalTime> times = new ArrayList<>();
        for (LocalTime time = clubHours.opening(); time.isBefore(clubHours.closing());
             time = time.plusMinutes(START_TIME_STEP_MIN)) {
            times.add(time);
        }
        return times;
    }

    @ModelAttribute("days")
    public EnumSet<DayOfWeek> days() {
        return EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }
}
