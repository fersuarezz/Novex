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
    private Long userId;


    public ProfileSession(UserService userService) {
        this.userService = userService;
    }

    public void changeProfileSession(long id) throws NotFoundException {
        userService.changeToUser(id);
        this.userId = id;
    }

    public Optional<UserDto> getCurrentUser() {
        if (userId != null) {
            try {
                return Optional.of(userService.changeToUser(userId));
            } catch (NotFoundException e) {
                userId = null;
            }
        }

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
