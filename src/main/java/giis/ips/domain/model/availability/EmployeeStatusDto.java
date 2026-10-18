package giis.ips.domain.model.availability;

import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.UserDto;

public record EmployeeStatusDto(EmployeeDto employee, EmployeeStatus status) {}
