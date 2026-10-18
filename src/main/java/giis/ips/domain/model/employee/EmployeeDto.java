package giis.ips.domain.model.employee;

import giis.ips.domain.model.workday.WorkdayDto;

import java.util.List;

public record EmployeeDto(
        long id,
        String nif,
        String name,
        String surname,
        String email,
        WorkdayDto currentWorkday,
        Long teamId,
        List<WorkdayDto> allWorkdays
) {

    public EmployeeDto(long id, String nif, String name, String surname, String email, WorkdayDto currentWorkday,
                       Long teamId) {
        this(id, nif, name, surname, email, currentWorkday, teamId, List.of());
    }

    public EmployeeDto withWorkdays(WorkdayDto currentWorkday, List<WorkdayDto> allWorkdays) {
        return new EmployeeDto(id, nif, name, surname, email, currentWorkday, teamId, allWorkdays);
    }
}
