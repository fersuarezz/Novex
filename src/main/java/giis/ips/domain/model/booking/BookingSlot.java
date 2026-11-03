package giis.ips.domain.model.booking;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Franja que ocupa una reserva: empieza a una hora en punto y dura {@link #DURATION}.
 */
public record BookingSlot(LocalDateTime start) {

    public static final Duration DURATION = Duration.ofMinutes(60);

    /**
     * Tiempo mínimo entre dos reservas de un socio en la misma instalación.
     */
    public static final Duration MIN_GAP = Duration.ofHours(24);

    public LocalDateTime end() {
        return start.plus(DURATION);
    }

    public boolean isOnTheHour() {
        return start.getMinute() == 0 && start.getSecond() == 0 && start.getNano() == 0;
    }

    /**
     * Indica si la franja coincide en algún momento con el intervalo {@code [from, to)} de ese día.
     */
    public boolean overlaps(LocalDate date, LocalTime from, LocalTime to) {
        return start.isBefore(date.atTime(to)) && date.atTime(from).isBefore(end());
    }

    /**
     * Indica si la otra reserva empieza a menos de {@link #MIN_GAP} de esta, antes o después.
     */
    public boolean isTooCloseTo(LocalDateTime otherStart) {
        return otherStart.isAfter(start.minus(MIN_GAP)) && otherStart.isBefore(start.plus(MIN_GAP));
    }
}
