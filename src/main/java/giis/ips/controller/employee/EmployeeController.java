package giis.ips.controller.employee;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.security.RequiresRole;
import giis.ips.service.employee.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/employees")
@RequiresRole(Role.ADMIN)
public class EmployeeController {

    private final EmployeeService employeeService;
    private final ClubHours clubHours;
    private final MessageSource messageSource;

    public EmployeeController(EmployeeService employeeService, ClubHours clubHours, MessageSource messageSource) {
        this.employeeService = employeeService;
        this.clubHours = clubHours;
        this.messageSource = messageSource;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("employees", employeeService.getAllActiveEmployees());
        return "employee/list";
    }

    @GetMapping("/new")
    public String showForm() {
        return "employee/new";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("employee") NewEmployeeDto employee,
            BindingResult binding,
            Model model,
            RedirectAttributes redirectAttributes,
            Locale locale
            ) {
        if (binding.hasErrors()) {
            model.addAttribute("errorKey", "employee.form.invalid");
            return "employee/new";
        }

        try {
            employeeService.createEmployee(employee);
        } catch (ApplicationException e) {
            model.addAttribute("errorKey", "error." + e.getKey());
            return "employee/new";
        }

        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage(
                "employee.created", new Object[] { employee.name(), employee.surname() }, locale));
        return "redirect:/employees";
    }

    //TODO: Por qué un post? y no hay cosas de aquí que serían mejor como rest? Es decir, se sirve la vista y esto ya va a nivel de API, no de vista
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            employeeService.deleteEmployee(id);
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
            return "redirect:/employees";
        }

        redirectAttributes.addFlashAttribute("mensajeOk",
                messageSource.getMessage("employee.deleted", null, locale));
        return "redirect:/employees";
    }

    @ModelAttribute
    public void addOptions(Model model) {
        model.addAttribute("dias", EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
        model.addAttribute("tipos", WorkdayType.values());
        model.addAttribute("horas", horasValidas());
    }

    private List<LocalTime> horasValidas() {
        List<LocalTime> horas = new ArrayList<>();
        for (LocalTime hora = clubHours.opening(); hora.isBefore(clubHours.closing()); hora = hora.plusHours(1)) {
            horas.add(hora);
        }
        return horas;
    }
}
