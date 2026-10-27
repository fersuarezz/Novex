package giis.ips.domain.model.dashboard;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
}
