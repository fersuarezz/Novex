package giis.ips.domain.model.team;

import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;

import java.util.List;

public record EmployeeScheduleDto(
        UserDto employee,
        List<WorkdayDto> workdays
) {
}
