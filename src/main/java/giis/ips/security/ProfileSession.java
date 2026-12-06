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
    /** Si ha entrado con correo y contraseña; falso si el usuario se ha elegido con el desplegable. */
    private boolean signedIn;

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
        this.signedIn = false;
    }

    /**
     * El usuario ha iniciado sesión con su correo y su contraseña: a partir de ahora la sesión es suya, con todos los
     * roles que tenga (socio, administrador, empleado, auditor).
     */
    public void login(long id) throws NotFoundException {
        userService.changeToUser(id);
        this.userId = id;
        this.signedIn = true;
    }

    public void logout() {
        this.userId = null;
        this.signedIn = false;
    }

    /**
     * Si hay un usuario con el que actuar. Con el inicio de sesión exigido, solo si ha entrado; con el desplegable
     * siempre, porque sin elegir se usa un administrador.
     */
    public boolean isAuthenticated() {
        return getCurrentUser().isPresent();
    }

    public Optional<UserDto> getCurrentUser() {
        // Quien ha entrado se queda sin ningún rol si, por ejemplo, su cuenta de auditor caduca con la sesión abierta
        if (signedIn && userService.getRoles(userId).isEmpty())
            logout();

        if (userId != null && (signedIn || !loginSettings.isLoginRequired())) {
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
        return getCurrentUser()
                .map(u -> userService.getRoles(u.id()))
                .orElse(Set.of());
    }
}
