package giis.ips.domain.model.auditor;

import java.time.LocalDate;

/** Lo que un administrador puede cambiar de una cuenta de auditor; la contraseña se genera aparte. */
public record UpdateAuditorAccountDto(
        String nif,
        String name,
        String surname,
        String email,
        LocalDate expiresOn) {
}
