package giis.ips.service.auditor;

import giis.ips.domain.model.auditor.AuditorAccountDto;
import giis.ips.domain.model.auditor.AuditorCredentials;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Las cuentas de los auditores externos. Sus datos personales están en {@code UserDao}. Una cuenta eliminada se
 * conserva, pero solo la ven {@link #isDeleted} y {@link #restore}.
 */
public interface AuditorAccountDao {
    /** Todas, caducadas incluidas; primero las que más tarde caducan. */
    List<AuditorAccountDto> getAll();

    Optional<AuditorAccountDto> findById(long userId);

    /** Las credenciales de la cuenta con ese correo, si es de un usuario activo y tiene contraseña. */
    Optional<AuditorCredentials> findCredentialsByEmail(String email);

    boolean isDeleted(long userId);

    /** Hace auditor a un usuario que ya existe. */
    void insert(long userId, String passwordHash, LocalDate expiresOn);

    /** Recupera una cuenta eliminada. */
    void restore(long userId, String passwordHash, LocalDate expiresOn);

    void updateExpiry(long userId, LocalDate expiresOn);

    void updatePassword(long userId, String passwordHash);

    /** Elimina la cuenta, que se queda sin contraseña. */
    void delete(long userId);
}
