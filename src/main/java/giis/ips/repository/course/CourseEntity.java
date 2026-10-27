package giis.ips.repository.course;

import java.time.LocalDate;
import java.time.LocalTime;

record CourseEntity(
        long id,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        LocalTime startTime,
        int durationMin,
        int activeDays,
        int capacity,
        long facilityId,
        String facilityName,
        Long instructorId,
        String instructorName,
        int enrolled,
        int waiting
) {
}
