package giis.ips.controller.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.facility.FacilityService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/facilities")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class FacilityController {

    private final FacilityService facilityService;

    public FacilityController(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) FacilityType type, Model model) {
        model.addAttribute("facilities", facilityService.getFacilities(type));
        model.addAttribute("selectedType", type);
        model.addAttribute("types", FacilityType.values());
        return "facility/list";
    }

    @GetMapping("/{id}/measurements")
    public String measurements(@PathVariable long id, Model model) throws ApplicationException {
        model.addAttribute("facility", facilityService.getPool(id));
        model.addAttribute("measurements", facilityService.getMeasurementHistory(id));
        return "facility/measurements";
    }
}
