package giis.ips.domain.model.auditor;

import java.time.LocalDate;

/**
 * Una contraseña recién generada, que el administrador debe enviar al auditor junto con el resto de datos de acceso.
 * Solo se conoce en este momento: lo que se guarda no permite recuperarla.
 *
 * @param passwordReset si la cuenta ya existía y solo cambia su contraseña
 */
public record IssuedAuditorAccount(String name, String surname, String email, String password, LocalDate expiresOn,
                                   boolean passwordReset) {
}
