package giis.ips.domain.model.employee;

import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record UpdateEmployeeDto(

        @NotBlank
        String nif,

        @NotBlank
        String name,

        @NotBlank
        String surname,

        @NotBlank
        @Email
        String email,

        @NotNull
        LocalTime startTime,

        @NotNull
        Set<DayOfWeek> activeDays,

        @NotNull
        LocalDate contractStartDate,

        @NotNull
        LocalDate contractEndDate,

        @NotNull
        WorkdayType workdayType,

        Long workdayId,

        Boolean confirmOverwrite
) {

    public UpdateEmployeeDto {
        confirmOverwrite = Boolean.TRUE.equals(confirmOverwrite);
    }

    public UpdateUserDto toUser() {
        return new UpdateUserDto(nif, name, surname, email);
    }

    public WorkdayDto toWorkday() {
        return new WorkdayDto(workdayId, workdayType, contractStartDate, contractEndDate, startTime, activeDays, null);
    }
}
