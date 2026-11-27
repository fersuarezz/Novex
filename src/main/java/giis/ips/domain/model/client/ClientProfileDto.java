package giis.ips.domain.model.client;

import java.time.LocalDate;

/**
 * Los datos personales del socio, tal como los ve y los rectifica en "Mi perfil".
 */
public record ClientProfileDto(
        long id,
        String nif,
        String name,
        String surname,
        String email,
        LocalDate birthDate,
        String iban,
        boolean acceptsCommunications
) {
}
