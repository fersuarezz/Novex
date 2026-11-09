package giis.ips.domain.model.dashboard;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Rango cerrado de días: tanto {@code from} como {@code to} están incluidos.
 */
public record DateRange(
        LocalDate from,
        LocalDate to
) {
    public DateRange {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From date must be before or equal to To date");
        }
    }

    /** Primer instante del rango (inclusive). */
    public LocalDateTime fromDateTime() {
        return from.atStartOfDay();
    }

    /** Primer instante posterior al rango, es decir, el comienzo del día siguiente a {@code to} (exclusivo). */
    public LocalDateTime toExclusiveDateTime() {
        return to.plusDays(1).atStartOfDay();
    }

    /** Días del rango, ambos extremos incluidos. */
    public long days() {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    /** Tramo para ver la evolución dentro del rango: días si abarca como mucho un mes; meses si es más largo. */
    public TimeBucket bucket() {
        return days() <= 31 ? TimeBucket.DAY : TimeBucket.MONTH;
    }

    /**
     * Parte el rango en tramos consecutivos según {@link #bucket()}. El primer y el último mes se recortan a los
     * días del rango: un año en curso acaba en el mes actual, hasta hoy.
     */
    public List<DateRange> split() {
        List<DateRange> parts = new ArrayList<>();
        for (LocalDate start = from; !start.isAfter(to); ) {
            LocalDate end = bucket() == TimeBucket.DAY ? start : start.withDayOfMonth(start.lengthOfMonth());
            if (end.isAfter(to)) {
                end = to;
            }
            parts.add(new DateRange(start, end));
            start = end.plusDays(1);
        }
        return parts;
    }

    public boolean contains(LocalDate day) {
        return !day.isBefore(from) && !day.isAfter(to);
    }
}
