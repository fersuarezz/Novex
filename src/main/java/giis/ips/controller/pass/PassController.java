package giis.ips.controller.pass;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.pass.PassService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/passes")
@RequiresRole(Role.CLIENT)
public class PassController {

    private final PassService passService;
    private final FacilityService facilityService;
    private final ProfileSession profileSession;

    public PassController(PassService passService, FacilityService facilityService, ProfileSession profileSession) {
        this.passService = passService;
        this.facilityService = facilityService;
        this.profileSession = profileSession;
    }

    @GetMapping
    public String getPasses(@RequestParam(required = false) String facilityType, Model model) throws ForbiddenException {
        long clientId = getClientId();

        model.addAttribute("passes", passService.getPasses(clientId, facilityType));
        model.addAttribute("facilityTypes", passFacilityTypes());
        model.addAttribute("selectedFacilityType", facilityType);

        return "passes/index";
    }

    @GetMapping("/new")
    public String newPassForm(Model model) {
        model.addAttribute("facilityTypes", passFacilityTypes());
        model.addAttribute("passTypes", passService.getPassTypes());
        return "passes/new";
    }

    private List<FacilityTypeDto> passFacilityTypes() {
        return facilityService.getFacilityTypes().stream()
                .filter(t -> t.bookType() == BookType.PASS)
                .toList();
    }

    private long getClientId() throws ForbiddenException {
        return profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"))
                .id();
    }
}
