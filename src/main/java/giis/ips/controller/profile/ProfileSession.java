package giis.ips.controller.profile;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserService;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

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

    //Esto no es lo más elegante, valorar si sacarlo al service...
    public UserDto getCurrentUser() {
        if (userId != null) {
            try {
                return userService.changeToUser(userId);
            } catch (NotFoundException e) {
                userId = null;
            }
        }

        return userService.listActiveUsers().stream()
                .filter(u -> u.role() == Role.ADMIN)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No hay ningún ADMIN activo"));
    }
}
