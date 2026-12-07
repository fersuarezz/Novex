package giis.ips.controller.employee;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.employee.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;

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

    @GetMapping("/{id}")
    public EmployeeDto getEmployee(@PathVariable long id) throws NotFoundException {
        return employeeService.getEmployee(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse create(@Valid @RequestBody NewEmployeeDto employee, Locale locale) throws ApplicationException {
        employeeService.createEmployee(employee);
        return new MessageResponse(messageSource.getMessage(
                "employee.created", new Object[]{employee.name(), employee.surname()}, locale));
    }

    @PutMapping("/{id}")
    public MessageResponse update(@PathVariable long id, @Valid @RequestBody UpdateEmployeeDto employee, Locale locale) throws ValidationException, NotFoundException {
        employeeService.update(id, employee);
        return new MessageResponse(messageSource.getMessage(
                "employee.updated", new Object[]{employee.name(), employee.surname()}, locale
        ));
    }

    @DeleteMapping("/{id}/workdays/{workdayId}")
    public MessageResponse deleteWorkday(@PathVariable long id, @PathVariable long workdayId, Locale locale) throws NotFoundException, ValidationException {
        employeeService.deleteWorkday(id, workdayId);
        return new MessageResponse(messageSource.getMessage("workday.deleted", null, locale));
    }

    /**
     * Genera una contraseña nueva para el empleado y la devuelve: es la única vez que se puede ver.
     */
    @PostMapping("/{id}/password")
    public PasswordResetResponse resetPassword(@PathVariable long id, Locale locale) throws NotFoundException {
        String password = employeeService.resetPassword(id);
        return new PasswordResetResponse(messageSource.getMessage("employee.passwordReset", null, locale), password);
    }

    @PostMapping("/{id}/deactivate")
    public MessageResponse deactivate(@PathVariable long id, Locale locale) throws NotFoundException, ValidationException {
        employeeService.deactivateEmployee(id);
        return new MessageResponse(messageSource.getMessage("employee.deactivated", null, locale));
    }
}
