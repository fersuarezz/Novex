package giis.ips.controller.employee;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.security.RequiresRole;
import giis.ips.service.employee.EmployeeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

@Controller
@RequestMapping("/employees")
@RequiresRole(Role.ADMIN)
public class EmployeeController {

    private final EmployeeService employeeService;
    private final ClubHours clubHours;

    public EmployeeController(EmployeeService employeeService, ClubHours clubHours) {
        this.employeeService = employeeService;
        this.clubHours = clubHours;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("employees", employeeService.getAllActiveEmployees());
        return "employee/list";
    }

    @ModelAttribute
    public void addOptions(Model model) {
        model.addAttribute("dias", EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
        model.addAttribute("tipos", WorkdayType.values());
        model.addAttribute("horas", horasValidas());
        model.addAttribute("hoy", LocalDate.now());
    }

    private List<LocalTime> horasValidas() {
        List<LocalTime> horas = new ArrayList<>();
        for (LocalTime hora = clubHours.opening(); hora.isBefore(clubHours.closing()); hora = hora.plusHours(1)) {
            horas.add(hora);
        }
        return horas;
    }
}
