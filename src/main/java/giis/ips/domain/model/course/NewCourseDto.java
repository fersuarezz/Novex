package giis.ips.domain.model.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

public record NewCourseDto(

        @NotNull
        @NotBlank
        String name,

        @NotNull
        LocalDate startDate,

        @NotNull
        LocalDate endDate,

        @NotNull
        LocalTime startTime,

        int durationMin,

        @NotNull
        Set<DayOfWeek> days,

        int capacity,

        @NotNull
        Long facilityId,

        @NotNull
        Long instructorId
) {

    public CourseSchedule schedule() {
        return new CourseSchedule(startDate, endDate, startTime, durationMin, days);
    }
}
