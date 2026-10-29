package giis.ips.controller.devTools;

import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.service.facility.FacilityService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dev-tools")
public class DevToolsController {

    private final FacilityService facilityService;

    public DevToolsController(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @GetMapping
    public String index() {
        return "redirect:/dev-tools/database";
    }

    @GetMapping("/database")
    public String database() {
        return "devtools/database";
    }

    @GetMapping("/facilities")
    public String facilities(Model model) {
        model.addAttribute("types", facilityService.getFacilityTypes());
        model.addAttribute("typeUsages", TypeUsage.values());
        return "devtools/facilities";
    }

}
