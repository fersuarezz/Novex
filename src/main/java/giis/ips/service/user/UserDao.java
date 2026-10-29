package giis.ips.service.user;

import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;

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
    boolean existsByEmail(String email);

    boolean isAdmin(long userId);

    boolean hasFamily(long userId);

    /**
     * Los roles del usuario: uno por cada tabla (admin, employee, client) en la que aparece. Vacío si no está en ninguna.
     */
    Set<Role> getRoles(long userId);

    /**
     * Crea solo la fila de usuario; quien la llama debe crear también la de su rol.
     */
    long create(NewUserDto newUser);

    void update(long userId, UpdateUserDto user);

    void deactivate(long userId);
}
