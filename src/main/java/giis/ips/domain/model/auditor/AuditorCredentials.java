package giis.ips.domain.model.auditor;

import java.time.LocalDate;

/**
 * Con qué se comprueba que un auditor puede iniciar sesión.
 */
public record AuditorCredentials(long auditorId, String passwordHash, LocalDate expiresOn) {
}
