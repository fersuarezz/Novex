package giis.ips.controller.profile;

import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.service.user.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@ControllerAdvice(annotations = Controller.class)
public class ProfileAdvice {

    private final UserService userService;
    private final ProfileSession profileSession;
    private final LoginSettings loginSettings;

    @Value("${app.devtools.enabled:false}")
    private boolean devToolsEnabled;

    public ProfileAdvice(UserService userService, ProfileSession profileSession, LoginSettings loginSettings) {
        this.userService = userService;
        this.profileSession = profileSession;
        this.loginSettings = loginSettings;
    }

    /**
     * Si se exige iniciar sesión: el menú muestra al usuario y "Salir" en vez del desplegable de perfiles.
     */
    @ModelAttribute("loginRequired")
    public boolean loginRequired() {
        return loginSettings.isLoginRequired();
    }

    /**
     * Si están activas las herramientas de desarrollo: sin ellas el menú no las enlaza.
     */
    @ModelAttribute("devToolsEnabled")
    public boolean devToolsEnabled() {
        return devToolsEnabled;
    }

    @ModelAttribute("activeProfiles")
    public List<UserDto> activeProfiles() {
        return userService.listActiveUsers();
    }

    @ModelAttribute("currentProfile")
    public UserDto currentProfile() {
        return profileSession.getCurrentUser().orElse(null);
    }

    /**
     * Nombres de los roles del usuario actual. Van como texto porque en EL
     * {@code currentRoles.contains('ADMIN')} no convierte 'ADMIN' al enum.
     */
    @ModelAttribute("currentRoles")
    public Set<String> currentRoles() {
        return profileSession.getCurrentRoles().stream()
                .map(Role::name)
                .collect(Collectors.toSet());
    }

    /**
     * Roles de cada perfil activo, por id, para el selector de perfil.
     */
    @ModelAttribute("profileRoles")
    public Map<Long, Set<Role>> profileRoles() {
        return userService.listActiveUsers().stream()
                .collect(Collectors.toMap(UserDto::id, u -> userService.getRoles(u.id())));
    }
}
