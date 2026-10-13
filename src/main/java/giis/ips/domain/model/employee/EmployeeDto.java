package giis.ips.domain.model.employee;

import giis.ips.domain.model.workday.WorkdayDto;

public record EmployeeDto(
        long id,
        String nif,
        String name,
        String surname,
        String email,
        WorkdayDto workday,
        Long teamId
) {

    public EmployeeDto withWorkday(WorkdayDto workday) {
        return new EmployeeDto(id, nif, name, surname, email, workday,teamId);
    }
}
