package giis.ips.domain.model.team;

import java.util.List;

public record NewTeamDto(
        String name,
        List<Long> employeeIds,
        List<Long> facilityIds
) {
    public NewTeamDto {
        name = name == null ? "" : name.trim();
        employeeIds = employeeIds == null ? List.of() : List.copyOf(employeeIds);
        facilityIds = facilityIds == null ? List.of() : List.copyOf(facilityIds);
    }
}
