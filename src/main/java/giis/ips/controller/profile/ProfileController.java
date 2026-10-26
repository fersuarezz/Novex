package giis.ips.controller.profile;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.security.ProfileSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final ProfileSession profileSession;

    public ProfileController(ProfileSession profileSession) {
        this.profileSession = profileSession;
    }

    @PostMapping("/change")
    public String changeProfile(@RequestParam long userId) throws NotFoundException {
        profileSession.changeProfileSession(userId);
        return "redirect:/home";
    }
}
