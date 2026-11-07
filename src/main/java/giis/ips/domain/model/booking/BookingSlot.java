package giis.ips.domain.model.booking;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Franja que ocupa una reserva: empieza a una hora en punto y dura una o dos horas.
 *
 * @param hours horas que dura, entre 1 y {@link #MAX_HOURS}
 */
public record BookingSlot(LocalDateTime start, int hours) {

    /** Unidad de reserva: las franjas empiezan a una hora en punto y duran horas enteras. */
    public static final Duration HOUR = Duration.ofHours(1);

    public static final int MIN_HOURS = 1;
    public static final int MAX_HOURS = 2;

    /** Lo más que puede durar una reserva; sirve para buscar las que empezaron antes y aún siguen. */
    public static final Duration MAX_DURATION = HOUR.multipliedBy(MAX_HOURS);

    /** Antes y después de una reserva, periodo en el que se cuentan las horas del socio del mismo tipo de instalación. */
    public static final Duration DAY = Duration.ofHours(24);

    /** Horas que puede sumar un socio de un mismo tipo de instalación en las {@link #DAY} antes y después de una reserva. */
    public static final int MAX_HOURS_PER_DAY = 2;

    /** Con cuánta antelación se puede reservar como mucho, desde este momento hasta el inicio de la reserva. */
    public static final Duration MAX_AHEAD = Duration.ofHours(72);

    /**
     * Franja de una hora.
     */
    public BookingSlot(LocalDateTime start) {
        this(start, MIN_HOURS);
    }

    public static boolean isValidHours(int hours) {
        return hours >= MIN_HOURS && hours <= MAX_HOURS;
    }

    public LocalDateTime end() {
        return start.plus(HOUR.multipliedBy(hours));
    }

    public boolean isOnTheHour() {
        return start.getMinute() == 0 && start.getSecond() == 0 && start.getNano() == 0;
    }

    /**
     * Inicio de cada hora de la franja, p. ej. 10:00 y 11:00 en una de 10:00 a 12:00.
     */
    public List<LocalDateTime> hourStarts() {
        return IntStream.range(0, hours).mapToObj(i -> start.plus(HOUR.multipliedBy(i))).toList();
    }

    /**
     * Indica si la franja coincide en algún momento con el intervalo {@code [from, to)} de ese día.
     */
    public boolean overlaps(LocalDate date, LocalTime from, LocalTime to) {
        return start.isBefore(date.atTime(to)) && date.atTime(from).isBefore(end());
    }

    /**
     * Indica si las dos franjas coinciden en algún momento.
     */
    public boolean overlaps(BookingSlot other) {
        return start.isBefore(other.end()) && other.start().isBefore(end());
    }

    /**
     * Indica si la franja ocupa la hora que empieza en {@code hourStart}.
     */
    public boolean covers(LocalDateTime hourStart) {
        return !hourStart.isBefore(start) && hourStart.isBefore(end());
    }
}
