package giis.ips.controller.profile;

import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.service.user.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice(annotations = Controller.class)
public class ProfileAdvice {

    private final UserService userService;
    private final ProfileSession profileSession;

    public ProfileAdvice(UserService userService, ProfileSession profileSession) {
        this.userService = userService;
        this.profileSession = profileSession;
    }

    @ModelAttribute("activeProfiles")
    public List<UserDto> activeProfiles() {
        return userService.listActiveUsers();
    }

    @ModelAttribute("currentProfile")
    public UserDto currentProfile() {
        return profileSession.getCurrentUser().orElse(null);
    }
}
