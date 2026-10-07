package giis.ips.controller.availability;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.availability.AvailabilityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/availability")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @RequiresRole(Role.ADMIN)
    @GetMapping("/facilities")
    public String facilities(@Valid AvailabilityQuery query, Model model) {
        if (query.isComplete()) {
            model.addAttribute("instant", query.instant());
            model.addAttribute("facilities", availabilityService.getAvailabilityByFacilities(query.instant()));
        }
        return "availability/facilities";
    }

    @RequiresRole(Role.ADMIN)
    @GetMapping("/teams")
    public String teams(AvailabilityQuery query, Model model) {
        if (query.isComplete()) {
            model.addAttribute("instant", query.instant());
            model.addAttribute("teams", availabilityService.getAvailabilityByTeams(query.instant()));
        }
        return "availability/teams";
    }

    @RequiresRole(Role.ADMIN)
    @GetMapping("/employees/{employeeId}")
    public String employeeDetail(@PathVariable long employeeId, AvailabilityQuery query,
                                 @RequestParam(defaultValue = "FACILITIES") AvailabilityView from,
                                 Model model) throws NotFoundException {
        if (!query.isComplete()) {
            return "redirect:/availability/" + from.path();
        }
        model.addAttribute("instant", query.instant());
        model.addAttribute("backView", from);
        model.addAttribute("employeeDetail", availabilityService.getEmployeeDetail(employeeId, query.instant()));
        return "availability/employee-detail";
    }

}
