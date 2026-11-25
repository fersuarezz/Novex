package giis.ips.security;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserService;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.util.Optional;
import java.util.Set;

@Component
@SessionScope
public class ProfileSession {

    private final UserService userService;
    private final LoginSettings loginSettings;
    private Long userId;
    /** Si entró con su correo y contraseña de socio: solo actúa como socio, aunque también sea personal. */
    private boolean memberLogin;


    public ProfileSession(UserService userService, LoginSettings loginSettings) {
        this.userService = userService;
        this.loginSettings = loginSettings;
    }

    /**
     * Cambia de usuario con el desplegable, con todos sus roles. Solo se puede si no se exige iniciar sesión.
     */
    public void changeProfileSession(long id) throws NotFoundException {
        userService.changeToUser(id);
        this.userId = id;
        this.memberLogin = false;
    }

    /**
     * El socio ha iniciado sesión: a partir de ahora la sesión es suya y solo como socio.
     */
    public void login(long id) throws NotFoundException {
        userService.changeToUser(id);
        this.userId = id;
        this.memberLogin = true;
    }

    public void logout() {
        this.userId = null;
        this.memberLogin = false;
    }

    /**
     * Si hay un usuario con el que actuar. Con el inicio de sesión exigido, solo si ha entrado; con el desplegable
     * siempre, porque sin elegir se usa un administrador.
     */
    public boolean isAuthenticated() {
        return getCurrentUser().isPresent();
    }

    public Optional<UserDto> getCurrentUser() {
        if (userId != null && (memberLogin || !loginSettings.isLoginRequired())) {
            try {
                return Optional.of(userService.changeToUser(userId));
            } catch (NotFoundException e) {
                logout();
            }
        }
        if (loginSettings.isLoginRequired())
            return Optional.empty();

        return userService.listActiveUsers().stream()
                .filter(u -> userService.getRoles(u.id()).contains(Role.ADMIN))
                .findFirst();
    }

    public Set<Role> getCurrentRoles() {
        Set<Role> roles = getCurrentUser()
                .map(u -> userService.getRoles(u.id()))
                .orElse(Set.of());
        if (memberLogin)
            return roles.contains(Role.CLIENT) ? Set.of(Role.CLIENT) : Set.of();
        return roles;
    }
}
