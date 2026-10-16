package giis.ips.controller.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.employee.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
@RequiresRole(Role.ADMIN)
public class EmployeeRestController {

    private final EmployeeService employeeService;
    private final MessageSource messageSource;

    public EmployeeRestController(EmployeeService employeeService, MessageSource messageSource) {
        this.employeeService = employeeService;
        this.messageSource = messageSource;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> create(@Valid @RequestBody NewEmployeeDto employee, Locale locale) throws ApplicationException {
        employeeService.createEmployee(employee);
        return Map.of("mensaje", messageSource.getMessage(
                "employee.created", new Object[]{employee.name(), employee.surname()}, locale));
    }

    @PostMapping("/{id}/deactivate")
    public Map<String, String> deactivate(@PathVariable long id, Locale locale) throws NotFoundException {
        employeeService.deactivateEmployee(id);
        return Map.of("mensaje", messageSource.getMessage("employee.deactivated", null, locale));
    }
}
