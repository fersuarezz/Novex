package giis.ips.domain.model.client;

import java.time.LocalDate;

/**
 * Lo que rellena quien se registra como socio.
 *
 * @param acceptedTerms          si ha marcado que acepta los términos y condiciones
 * @param acceptedCommunications si consiente, de forma opcional, recibir comunicaciones del club
 */
public record NewClientDto(
        String nif,
        String name,
        String surname,
        String email,
        LocalDate birthDate,
        String iban,
        String password,
        String passwordConfirmation,
        boolean acceptedTerms,
        boolean acceptedCommunications
) {

    /** Sin consentimiento para comunicaciones, que es lo que ocurre si no marca la casilla. */
    public NewClientDto(String nif, String name, String surname, String email, LocalDate birthDate, String iban,
                        String password, String passwordConfirmation, boolean acceptedTerms) {
        this(nif, name, surname, email, birthDate, iban, password, passwordConfirmation, acceptedTerms, false);
    }
}
