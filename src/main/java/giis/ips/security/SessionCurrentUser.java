package giis.ips.security;

import giis.ips.domain.model.user.UserDto;
import giis.ips.service.audit.CurrentUser;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.Optional;

/**
 * El usuario de la sesión ({@link ProfileSession}). Fuera de una petición web no hay sesión: la acción es del sistema.
 */
@Component
public class SessionCurrentUser implements CurrentUser {

    private final ProfileSession profileSession;

    public SessionCurrentUser(ProfileSession profileSession) {
        this.profileSession = profileSession;
    }

    @Override
    public Optional<Long> id() {
        if (RequestContextHolder.getRequestAttributes() == null) {
            return Optional.empty();
        }
        return profileSession.getCurrentUser().map(UserDto::id);
    }
}
