package giis.ips.domain.model.employee;

import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record NewEmployeeDto(

        @NotNull
        @NotBlank
        String nif,

        @NotNull
        @NotBlank
        String name,

        @NotNull
        @NotBlank
        String surname,

        @NotNull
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

        /** Si es entrenador: puede impartir cursos, pero no puede formar parte de un equipo de trabajo. */
        Boolean instructor,

        /** Con la que entrará en la aplicación; sin ella no puede iniciar sesión. */
        String password
) {

    public NewEmployeeDto {
        instructor = Boolean.TRUE.equals(instructor);
        password = password == null || password.isEmpty() ? null : password;
    }

    public NewUserDto toUser() {
        return new NewUserDto(nif, name, surname, email, true);
    }

    public WorkdayDto toWorkday() {
        return new WorkdayDto(null, workdayType, contractStartDate, contractEndDate, startTime, activeDays, null);
    }
}
