package giis.ips.domain.model.team;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record NewTeamDto(
        @NotNull
        @NotBlank
        String name,
        @NotNull
        @NotEmpty
        List<Long> employeeIds,
        @NotNull
        @NotEmpty
        List<Long> facilityIds
) {
    public NewTeamDto {
        name = name == null ? "" : name.trim();
        employeeIds = employeeIds == null ? List.of() : List.copyOf(employeeIds);
        facilityIds = facilityIds == null ? List.of() : List.copyOf(facilityIds);
    }
}
