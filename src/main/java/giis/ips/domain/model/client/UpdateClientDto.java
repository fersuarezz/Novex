package giis.ips.domain.model.client;

import java.time.LocalDate;

/**
 * Datos personales que el socio puede rectificar.
 */
public record UpdateClientDto(
        String nif,
        String name,
        String surname,
        String email,
        LocalDate birthDate,
        String iban,
        boolean acceptsCommunications
) {
}
