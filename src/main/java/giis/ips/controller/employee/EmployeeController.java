package giis.ips.controller.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.security.RequiresRole;
import giis.ips.service.employee.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/employees")
@RequiresRole(Role.ADMIN)
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/new")
    public String showForm() {
        return "employee/new";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("employee")NewEmployeeDto employee,
            BindingResult binding,
            Model model
            ) {
        if (binding.hasErrors()) {
            model.addAttribute("errorKey", "employee.form.invalid");
            return "employee/new";
        }

        try {
            employeeService.createEmployee(employee);
        } catch (ApplicationException e) {
            model.addAttribute("errorKey", e.getKey());
            return "employee/new";
        }
        return "redirect:/";
    }

    @ModelAttribute
    public void addOptions(Model model) {
        model.addAttribute("dias", EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
        model.addAttribute("tipos", WorkdayType.values());
        model.addAttribute("horas", IntStream.range(0, 24).mapToObj(h -> LocalTime.of(h, 0)).toList());
    }
}
