package giis.ips.domain.model.auditor;

import java.time.LocalDate;

/**
 * Los datos con los que un administrador crea la cuenta de un auditor externo.
 *
 * @param expiresOn último día en que la cuenta se podrá usar
 */
public record NewAuditorAccountDto(String nif, String name, String surname, String email, LocalDate expiresOn) {
}
