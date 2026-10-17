
package giis.ips.domain.model.absence;

import giis.ips.domain.model.employee.EmployeeDto;

public record PendingAbsenceDto(
        AbsenceRequestDto request,
        EmployeeDto employee,
        String teamName) {

}
