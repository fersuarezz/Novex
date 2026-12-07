package giis.ips.controller.devTools;

import giis.ips.domain.model.facility.BookType;
import giis.ips.security.LoginMode;
import giis.ips.security.LoginSettings;
import giis.ips.service.facility.FacilityService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@ConditionalOnProperty(name = "app.devtools.enabled", havingValue = "true")
@Controller
@RequestMapping("/dev-tools")
public class DevToolsController {

    private final FacilityService facilityService;
    private final LoginSettings loginSettings;

    public DevToolsController(FacilityService facilityService, LoginSettings loginSettings) {
        this.facilityService = facilityService;
        this.loginSettings = loginSettings;
    }

    @GetMapping
    public String index() {
        return "redirect:/dev-tools/database";
    }

    @GetMapping("/database")
    public String database(Model model) {
        model.addAttribute("loginModes", LoginMode.values());
        model.addAttribute("loginMode", loginSettings.getMode());
        return "devtools/database";
    }

    @GetMapping("/facilities")
    public String facilities(Model model) {
        model.addAttribute("types", facilityService.getFacilityTypes());
        model.addAttribute("bookTypes", BookType.values());
        return "devtools/facilities";
    }

}
