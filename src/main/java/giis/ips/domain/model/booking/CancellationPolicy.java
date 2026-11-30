package giis.ips.domain.model.booking;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Reglas de cancelación de reservas, configurables en {@code booking.cancellation.*}: hasta cuándo puede cancelar un
 * socio, cuándo recupera el uso del bono, cuándo se le prohíbe cancelar por hacerlo demasiado y con qué se le
 * compensa si cancela el club.
 *
 * @param minNotice            antelación mínima con la que se puede cancelar una reserva
 * @param refundNotice         cancelando con al menos esta antelación se devuelve el uso del bono
 * @param penaltyCancellations cancelaciones del socio dentro de {@code penaltyWindow} que provocan la penalización
 * @param penaltyWindow        periodo hacia atrás en el que se cuentan las cancelaciones
 * @param penaltyDuration      cuánto tiempo no puede cancelar el socio penalizado
 * @param clubExtraUses        usos extra con los que se compensa cada reserva que cancela el club
 */
@ConfigurationProperties(prefix = "booking.cancellation")
public record CancellationPolicy(
        @DefaultValue("1h") Duration minNotice,
        @DefaultValue("12h") Duration refundNotice,
        @DefaultValue("3") int penaltyCancellations,
        @DefaultValue("7d") Duration penaltyWindow,
        @DefaultValue("7d") Duration penaltyDuration,
        @DefaultValue("1") int clubExtraUses
) {
    /** Los valores del club si no se configura otra cosa. */
    public static final CancellationPolicy DEFAULT = new CancellationPolicy(Duration.ofHours(1), Duration.ofHours(12),
            3, Duration.ofDays(7), Duration.ofDays(7), 1);

    public CancellationPolicy {
        if (minNotice.isNegative() || refundNotice.isNegative() || penaltyCancellations < 1
                || !positive(penaltyWindow) || !positive(penaltyDuration) || clubExtraUses < 1) {
            throw new IllegalArgumentException("booking.cancellation: las antelaciones no pueden ser negativas y el "
                    + "resto de valores deben ser positivos");
        }
    }

    private static boolean positive(Duration duration) {
        return !duration.isNegative() && !duration.isZero();
    }

    /**
     * Usos que vuelven al bono por cada reserva que cancela el club: el que gastó y los de compensación.
     */
    public int clubReturnedUses() {
        return 1 + clubExtraUses;
    }

    /**
     * Último momento en el que se puede cancelar una reserva que empieza en {@code start}.
     */
    public LocalDateTime deadline(LocalDateTime start) {
        return start.minus(minNotice);
    }

    /**
     * Último momento en el que, al cancelar, se devuelve el uso del bono.
     */
    public LocalDateTime refundDeadline(LocalDateTime start) {
        return start.minus(refundNotice);
    }

    public boolean canCancel(LocalDateTime start, LocalDateTime now) {
        return !now.isAfter(deadline(start));
    }

    /**
     * Si cancelar (o pedir cancelar) en {@code when} una reserva que empieza en {@code start} devuelve el uso.
     */
    public boolean refunds(LocalDateTime start, LocalDateTime when) {
        return !when.isAfter(refundDeadline(start));
    }
}
