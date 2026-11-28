package giis.ips.domain.model.auditor;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * La cuenta de un auditor externo.
 *
 * @param expiresOn   último día en que se puede usar
 * @param hasPassword si se puede iniciar sesión con ella
 */
public record AuditorAccountDto(long userId, String nif, String name, String surname, String email,
                                LocalDate expiresOn, boolean hasPassword) {

    public boolean expiredOn(LocalDate date) {
        return expiresOn.isBefore(date);
    }

    /** Días que quedan desde esa fecha hasta el último en que se puede usar; negativo si ya ha pasado. */
    public long daysLeftOn(LocalDate date) {
        return ChronoUnit.DAYS.between(date, expiresOn);
    }
}
