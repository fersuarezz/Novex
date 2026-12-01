package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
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

    /**
     * Momento en el que se cumple {@code amount} de tiempo hábil contando desde {@code from}: solo corre mientras
     * el club está abierto. Si {@code from} cae con el club cerrado, se empieza a contar en la siguiente apertura.
     */
    public LocalDateTime plusOpenTime(LocalDateTime from, Duration amount) {
        if (amount.isNegative())
            throw new IllegalArgumentException("El tiempo hábil no puede ser negativo: " + amount);
        LocalDateTime cursor = from;
        Duration remaining = amount;
        while (true) {
            LocalDate day = cursor.toLocalDate();
            LocalDateTime dayClose = day.atTime(closing);
            if (!isOpenOn(day.getDayOfWeek()) || !cursor.isBefore(dayClose)) {
                cursor = day.plusDays(1).atTime(opening);
                continue;
            }
            LocalDateTime dayOpen = day.atTime(opening);
            if (cursor.isBefore(dayOpen))
                cursor = dayOpen;
            Duration leftToday = Duration.between(cursor, dayClose);
            if (remaining.compareTo(leftToday) <= 0)
                return cursor.plus(remaining);
            remaining = remaining.minus(leftToday);
            cursor = day.plusDays(1).atTime(opening);
        }
    }
}

