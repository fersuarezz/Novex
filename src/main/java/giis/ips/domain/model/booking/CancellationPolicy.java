package giis.ips.domain.model.booking;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Reglas para que un socio cancele sus reservas: hasta cuándo puede, cuándo recupera el uso del bono y cuándo se le
 * prohíbe reservar por cancelar demasiado; y con qué se le compensa si cancela el club.
 */
public final class CancellationPolicy {

    /** Antelación mínima con la que se puede cancelar una reserva. */
    public static final Duration MIN_NOTICE = Duration.ofHours(1);

    /** Cancelando con al menos esta antelación se devuelve el uso del bono. */
    public static final Duration REFUND_NOTICE = Duration.ofHours(12);

    /** Cancelaciones del socio dentro de {@link #PENALTY_WINDOW} que provocan la penalización. */
    public static final int PENALTY_CANCELLATIONS = 3;

    /** Periodo en el que se cuentan las cancelaciones: los últimos 7 días. */
    public static final Duration PENALTY_WINDOW = Duration.ofDays(7);

    /** Cuánto tiempo no puede cancelar el socio penalizado, desde la cancelación que lo provoca. */
    public static final Duration PENALTY_DURATION = Duration.ofDays(7);

    /** Usos extra con los que se compensa cada reserva que cancela el club. */
    public static final int CLUB_EXTRA_USES = 1;

    /** Usos que vuelven al bono por cada reserva que cancela el club: el que gastó y los de compensación. */
    public static final int CLUB_RETURNED_USES = 1 + CLUB_EXTRA_USES;

    private CancellationPolicy() {
    }

    /**
     * Último momento en el que se puede cancelar una reserva que empieza en {@code start}.
     */
    public static LocalDateTime deadline(LocalDateTime start) {
        return start.minus(MIN_NOTICE);
    }

    /**
     * Último momento en el que, al cancelar, se devuelve el uso del bono.
     */
    public static LocalDateTime refundDeadline(LocalDateTime start) {
        return start.minus(REFUND_NOTICE);
    }

    public static boolean canCancel(LocalDateTime start, LocalDateTime now) {
        return !now.isAfter(deadline(start));
    }

    /**
     * Si cancelar (o pedir cancelar) en {@code when} una reserva que empieza en {@code start} devuelve el uso.
     */
    public static boolean refunds(LocalDateTime start, LocalDateTime when) {
        return !when.isAfter(refundDeadline(start));
    }
}
