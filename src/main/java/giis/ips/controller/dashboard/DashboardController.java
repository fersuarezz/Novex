package giis.ips.controller.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.dashboard.DashboardService;
import giis.ips.service.facility.FacilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dashboard")
@RequiresRole(Role.ADMIN)
@RequiredArgsConstructor
public class DashboardController {

    static final String VIEW = "dashboard/index";

    private final DashboardService dashboardService;
    private final FacilityService facilityService;

    @GetMapping
    public String dashboard(DashboardQuery query, Model model) throws NotFoundException {
        model.addAttribute("dashboard", dashboardService.getDashboard(query.periodOrDefault(), query.filter()));
        model.addAttribute("periods", DashboardPeriod.values());
        model.addAttribute("activities", DashboardActivity.values());
        model.addAttribute("facilities", facilityService.listFacilities());
        model.addAttribute("facilityTypes", facilityService.getFacilityTypes());
        return VIEW;
    }
}
