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
    /**
     * Con qué rol entró con correo y contraseña (socio o auditor): solo actúa con él, aunque tenga más. Nulo si no ha
     * entrado así.
     */
    private Role loginRole;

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
        this.loginRole = null;
    }

    /**
     * El socio ha iniciado sesión: a partir de ahora la sesión es suya y solo como socio.
     */
    public void login(long id) throws NotFoundException {
        enter(id, Role.CLIENT);
    }

    /**
     * El auditor ha iniciado sesión con la cuenta que le han dado: la sesión dura, como mucho, hasta que caduque.
     */
    public void loginAsAuditor(long id) throws NotFoundException {
        enter(id, Role.AUDITOR);
    }

    public void logout() {
        this.userId = null;
        this.loginRole = null;
    }

    /**
     * Si hay un usuario con el que actuar. Con el inicio de sesión exigido, solo si ha entrado; con el desplegable
     * siempre, porque sin elegir se usa un administrador.
     */
    public boolean isAuthenticated() {
        return getCurrentUser().isPresent();
    }

    public Optional<UserDto> getCurrentUser() {
        // La cuenta de auditor puede caducar con la sesión abierta
        if (loginRole == Role.AUDITOR && !userService.getRoles(userId).contains(Role.AUDITOR))
            logout();

        if (userId != null && (loginRole != null || !loginSettings.isLoginRequired())) {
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
        if (loginRole != null)
            return roles.contains(loginRole) ? Set.of(loginRole) : Set.of();
        return roles;
    }

    private void enter(long id, Role role) throws NotFoundException {
        userService.changeToUser(id);
        this.userId = id;
        this.loginRole = role;
    }
}
