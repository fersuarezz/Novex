package giis.ips.config;

import giis.ips.domain.model.workday.WorkdayType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

@Component
public class ClubSchedule {

    private static final Set<DayOfWeek> OPEN_DAYS =
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);

    private final LocalTime openingTime;
    private final LocalTime closingTime;
    private final int fullTimeHours;
    private final int partTimeHours;

    @Autowired
    public ClubSchedule(
            @Value("${club.schedule.opening-time:07:00}") String openingTimeText,
            @Value("${club.schedule.closing-time:22:00}") String closingTimeText,
            @Value("${club.schedule.full-time-hours:8}") int fullTimeHours,
            @Value("${club.schedule.part-time-hours:4}") int partTimeHours) {
        this(LocalTime.parse(openingTimeText), LocalTime.parse(closingTimeText), fullTimeHours, partTimeHours);
    }

    public ClubSchedule(LocalTime openingTime, LocalTime closingTime, int fullTimeHours, int partTimeHours) {
        this.openingTime = openingTime;
        this.closingTime = closingTime;
        this.fullTimeHours = fullTimeHours;
        this.partTimeHours = partTimeHours;
    }

    public boolean isOpenAt(LocalDateTime instant) {
        LocalTime time = instant.toLocalTime();
        return OPEN_DAYS.contains(instant.getDayOfWeek())
                && !time.isBefore(openingTime) && time.isBefore(closingTime);
    }

    public Duration shiftDuration(WorkdayType workdayType) {
        return Duration.ofHours(workdayType == WorkdayType.FULL_TIME ? fullTimeHours : partTimeHours);
    }
}