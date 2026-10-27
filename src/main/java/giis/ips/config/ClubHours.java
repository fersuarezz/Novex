package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

@ConfigurationProperties(prefix = "club.schedule")
public record ClubHours(
        @Name("opening-time") LocalTime opening,
        @Name("closing-time") LocalTime closing
) {
    private static final Set<DayOfWeek> OPEN_DAYS =
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);

    public boolean isOpenOn(DayOfWeek day) {
        return OPEN_DAYS.contains(day);
    }

    public boolean isOpenAt(LocalDateTime instant) {
        LocalTime time = instant.toLocalTime();
        return isOpenOn(instant.getDayOfWeek())
                && !time.isBefore(opening) && time.isBefore(closing);
    }
}

