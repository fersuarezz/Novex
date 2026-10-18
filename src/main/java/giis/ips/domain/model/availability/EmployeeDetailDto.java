package giis.ips.domain.model.availability;

import giis.ips.domain.model.employee.EmployeeDto;

public record EmployeeDetailDto(EmployeeDto employee,
                                String teamName,
                                EmployeeStatus status) {}
