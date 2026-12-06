package giis.ips.service.auditor;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.auditor.AuditorAccountDto;
import giis.ips.domain.model.auditor.IssuedAuditorAccount;
import giis.ips.domain.model.auditor.NewAuditorAccountDto;
import giis.ips.domain.model.auditor.UpdateAuditorAccountDto;

import java.util.List;

public interface AuditorAccountService {
    List<AuditorAccountDto> list();

    /**
     * Crea la cuenta de un auditor externo con una contraseña generada. Con el NIF de un auditor cuya cuenta se
     * eliminó, se recupera con los datos nuevos.
     */
    IssuedAuditorAccount create(NewAuditorAccountDto account) throws ApplicationException;

    /** Cambia los datos y la caducidad de una cuenta; la contraseña no cambia. */
    void update(long auditorId, UpdateAuditorAccountDto account) throws ApplicationException;

    /** Genera una contraseña nueva, que sustituye a la que hubiera. La cuenta no puede estar caducada. */
    IssuedAuditorAccount resetPassword(long auditorId) throws ApplicationException;

    /**
     * Elimina la cuenta: el auditor deja de poder entrar, también si tiene la sesión abierta. Lo que hizo sigue en
     * el registro de auditoría.
     */
    void delete(long auditorId) throws ApplicationException;

    /**
     * Si el usuario tiene una cuenta de auditor, y ha caducado.
     */
    boolean hasExpiredAccount(long userId);
}
