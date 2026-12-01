package giis.ips.domain.model.client;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Lo propio del socio que se guarda al registrarse; los datos comunes de usuario van aparte.
 */
public record MemberRegistration(
        LocalDate birthDate,
        String iban,
        String passwordHash,
        Instant termsAcceptedAt,
        boolean acceptsCommunications
) {
}
