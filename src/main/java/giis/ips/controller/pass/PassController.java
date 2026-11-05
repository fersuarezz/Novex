package giis.ips.controller.pass;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.pass.PassService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;


@Controller
@RequestMapping("/passes")
@RequiresRole(Role.CLIENT)
public class PassController {

    private final PassService passService;
    private final ProfileSession profileSession;

    public PassController(PassService passService, ProfileSession profileSession) {
        this.passService = passService;
        this.profileSession = profileSession;
    }

    @GetMapping
    public String getPasses(@RequestParam(required = false) String facilityType, Model model) throws ForbiddenException {
        long clientId = getClientId();

        model.addAttribute("passes", passService.getPasses(clientId, facilityType));
        model.addAttribute("facilityTypes", passService.getPassFacilityTypes());
        model.addAttribute("selectedFacilityType", facilityType);

        return "passes/index";
    }

    @GetMapping("/new")
    public String newPassForm(Model model) {
        model.addAttribute("facilityTypes", passService.getPassFacilityTypes());
        model.addAttribute("passTypes", passService.getPassTypes());
        return "passes/new";
    }

    private long getClientId() throws ForbiddenException {
        return profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"))
                .id();
    }
}
