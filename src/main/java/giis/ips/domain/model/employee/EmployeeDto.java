package giis.ips.domain.model.employee;

import giis.ips.domain.model.workday.WorkdayDto;

import java.util.List;

public record EmployeeDto(
        long id,
        String nif,
        String name,
        String surname,
        String email,
        WorkdayDto workday,
        Long teamId,
        List<WorkdayDto> workdays
) {

    public EmployeeDto(long id, String nif, String name, String surname, String email, WorkdayDto workday,
                       Long teamId) {
        this(id, nif, name, surname, email, workday, teamId, List.of());
    }

    public EmployeeDto withWorkdays(WorkdayDto workday, List<WorkdayDto> workdays) {
        return new EmployeeDto(id, nif, name, surname, email, workday, teamId, workdays);
    }
}
