package giis.ips.service.user;

import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserCredentials;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.user.UserIdentity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Acceso a los datos comunes de cualquier usuario, sea administrador, empleado o cliente.
 * Lo propio de cada rol está en {@code EmployeeDao} y {@code ClientDao}.
 */
public interface UserDao {
    List<UserDto> getAllActive();
    Optional<UserDto> getById(long id);

    /**
     * Los usuarios con esos identificadores, estén activos o no. Los que no existen no aparecen.
     */
    List<UserDto> getByIds(Collection<Long> ids);

    boolean existsByNif(String nif);

    Optional<UserIdentity> findByNif(String nif);
    boolean existsByEmail(String email);

    boolean isAdmin(long userId);

    /**
     * Los roles del usuario: uno por cada tabla (admin, employee, client, auditor) en la que aparece; un socio dado de
     * baja ya no tiene el de cliente y un auditor con la cuenta caducada o eliminada no tiene el de auditor. Vacío si no tiene
     * ninguno.
     */
    Set<Role> getRoles(long userId);

    /**
     * La contraseña del usuario activo con ese correo; vacío si no existe o no tiene.
     */
    Optional<UserCredentials> findCredentialsByEmail(String email);

    /**
     * La contraseña (hasheada) del usuario; vacío si no tiene.
     */
    Optional<String> findPasswordHash(long userId);

    /**
     * Fija (ya hasheada) la contraseña del usuario, que vale para todos sus roles; null para quitársela.
     */
    void setPassword(long userId, String passwordHash);

    /**
     * Crea solo la fila de usuario; quien la llama debe crear también la de su rol.
     */
    long create(NewUserDto newUser);

    void update(long userId, UpdateUserDto user);

    void deactivate(long userId);

    void activate(long userId);

    /**
     * Borra los datos personales del usuario, que queda inactivo. Conserva la fila porque otras tablas la referencian,
     * con un DNI y un correo que ya no son de nadie.
     */
    void anonymize(long userId);
}
