package giis.ips.controller.profile;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final ProfileSession profileSession;
    private final LoginSettings loginSettings;

    public ProfileController(ProfileSession profileSession, LoginSettings loginSettings) {
        this.profileSession = profileSession;
        this.loginSettings = loginSettings;
    }

    /**
     * Cambiar de usuario sin contraseña es una herramienta de desarrollo: con el inicio de sesión exigido no se puede.
     */
    @PostMapping("/change")
    public String changeProfile(@RequestParam long userId) throws NotFoundException, ForbiddenException {
        if (loginSettings.isLoginRequired())
            throw new ForbiddenException("forbidden");
        profileSession.changeProfileSession(userId);
        return "redirect:/home";
    }
}
