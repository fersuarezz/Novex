package giis.ips.controller.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.dashboard.DashboardService;
import giis.ips.service.facility.FacilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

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
        DateRange custom = query.customRange().orElse(null);
        model.addAttribute("query", query);
        model.addAttribute("customRange", custom);
        model.addAttribute("invalidRange", query.invalidRange());
        model.addAttribute("comparing", query.comparing());
        if (query.comparing()) {
            addComparison(query, custom, model);
        } else {
            model.addAttribute("dashboard", custom != null
                    ? dashboardService.getDashboardInRange(custom, query.filter())
                    : dashboardService.getDashboard(query.periodOrDefault(), query.filter()));
        }
        model.addAttribute("periods", DashboardPeriod.values());
        model.addAttribute("activities", DashboardActivity.values());
        model.addAttribute("facilities", facilityService.listFacilities());
        model.addAttribute("facilityTypes", facilityService.getFacilityTypes());
        model.addAttribute("maxSeries", ComparisonDto.MAX_SERIES);
        model.addAttribute("minSeries", ComparisonDto.MIN_SERIES);
        model.addAttribute("compareDimensions", CompareBy.values());
        return VIEW;
    }

    /**
     * Con menos de dos elementos no hay nada que comparar: se dibuja solo el selector, para que el administrador
     * vaya marcando, y la vista explica qué falta.
     */
    private void addComparison(DashboardQuery query, DateRange custom, Model model) throws NotFoundException {
        DateRange range = custom != null ? custom : dashboardService.rangeOf(query.periodOrDefault());
        List<DashboardFilter> filters = query.comparedFilters();
        model.addAttribute("range", range);
        if (filters.size() >= ComparisonDto.MIN_SERIES) {
            model.addAttribute("comparison", dashboardService.compare(range, filters));
        }
        model.addAttribute("comparedFilters", filters);
        model.addAttribute("compareBy", query.compareByOrDefault());
        model.addAttribute("picked", query.picks());
    }
}
