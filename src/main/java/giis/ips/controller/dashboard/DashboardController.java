package giis.ips.controller.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.ComparisonRequest;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.dashboard.DashboardService;
import giis.ips.service.facility.FacilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.support.RequestContextUtils;
import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/dashboard")
@RequiresRole(Role.ADMIN)
@RequiredArgsConstructor
public class DashboardController {

    static final String VIEW = "dashboard/index";

    private final DashboardService dashboardService;
    private final FacilityService facilityService;
    private final CubeAssembler cubeAssembler;

    @GetMapping
    public String dashboard(DashboardQuery query, Model model, HttpServletRequest request) throws NotFoundException {
        DateRange custom = query.customRange().orElse(null);
        List<FacilityDto> facilities = facilityService.listFacilities();
        List<FacilityTypeDto> facilityTypes = facilityService.getFacilityTypes();
        model.addAttribute("query", query);
        model.addAttribute("customRange", custom);
        model.addAttribute("invalidRange", query.invalidRange());
        model.addAttribute("mode", query.modeOrDefault());
        model.addAttribute("comparing", query.comparing() || query.exploring());
        model.addAttribute("exploring", query.exploring());
        if (query.comparing()) {
            addComparison(query, custom, model);
        } else if (query.exploring()) {
            addExploration(query, custom, facilities, facilityTypes, model, request);
        } else {
            model.addAttribute("dashboard", custom != null
                    ? dashboardService.getDashboardInRange(custom, query.filter())
                    : dashboardService.getDashboard(query.periodOrDefault(), query.filter()));
        }
        model.addAttribute("today", dashboardService.rangeOf(DashboardPeriod.MONTH).to());
        model.addAttribute("periods", DashboardPeriod.values());
        model.addAttribute("activities", DashboardActivity.values());
        model.addAttribute("facilities", facilities);
        model.addAttribute("facilityTypes", facilityTypes);
        model.addAttribute("maxSeries", ComparisonDto.MAX_SERIES);
        model.addAttribute("minSeries", ComparisonDto.MIN_SERIES);
        model.addAttribute("compareDimensions", CompareBy.values());
        return VIEW;
    }

    /**
     * Con menos de dos elementos no hay nada que comparar: se dibuja solo el selector, para que el administrador
     * vaya marcando, y la vista explica qué falta. Sin elegir por qué partir, entrar en comparar ya muestra algo:
     * bonos frente a cursillos.
     */
    private void addComparison(DashboardQuery query, DateRange custom, Model model) throws NotFoundException {
        DateRange range = baseRange(query, custom);
        Axis rows = query.rows().orElseGet(() -> Axis.of(CompareBy.ACTIVITY, enumNames(DashboardActivity.values())));
        model.addAttribute("range", range);
        model.addAttribute("rows", rows);
        List<ComparisonRequest> requests = requests(rows, null, range, query.filter());
        if (requests.size() >= ComparisonDto.MIN_SERIES) {
            model.addAttribute("comparison", dashboardService.compare(requests));
        }
    }

    /**
     * Cruza dos dimensiones y manda al navegador todas las cifras de todas las celdas. Sin elegir nada aún, parte
     * bonos y cursillos por tipo de instalación: ya es un cruce de dos dimensiones.
     */
    private void addExploration(DashboardQuery query, DateRange custom, List<FacilityDto> facilities,
                                List<FacilityTypeDto> facilityTypes, Model model, HttpServletRequest request)
            throws NotFoundException {
        DateRange range = baseRange(query, custom);
        boolean untouched = query.rows().isEmpty();
        Axis rows = query.rows().orElseGet(() -> Axis.of(CompareBy.ACTIVITY, enumNames(DashboardActivity.values())));
        Axis cols = untouched
                ? Axis.of(CompareBy.TYPE, facilityTypes.stream().map(FacilityTypeDto::name).toList())
                : query.cols().orElse(null);
        model.addAttribute("range", range);
        model.addAttribute("rows", rows);
        model.addAttribute("cols", cols);
        List<ComparisonRequest> requests = requests(rows, cols, range, query.filter());
        if (!requests.isEmpty()) {
            ComparisonDto cube = dashboardService.explore(requests);
            model.addAttribute("comparison", cube);
            model.addAttribute("cubeJson", cubeAssembler.assemble(cube, rows, cols, facilities,
                    RequestContextUtils.getLocale(request)));
        }
    }

    private DateRange baseRange(DashboardQuery query, DateRange custom) {
        return custom != null ? custom : dashboardService.rangeOf(query.periodOrDefault());
    }

    /** Un elemento por cada opción de las filas y, si las hay, de las columnas: por filas, como los lee el cubo. */
    private static List<ComparisonRequest> requests(Axis rows, Axis cols, DateRange range, DashboardFilter filter) {
        ComparisonRequest base = new ComparisonRequest(range, filter);
        List<ComparisonRequest> requests = new ArrayList<>();
        for (String row : rows.picks()) {
            ComparisonRequest inRow = rows.apply(base, row);
            if (cols == null) {
                requests.add(inRow);
            } else {
                cols.picks().forEach(col -> requests.add(cols.apply(inRow, col)));
            }
        }
        return requests;
    }

    private static List<String> enumNames(Enum<?>[] values) {
        return java.util.Arrays.stream(values).map(Enum::name).toList();
    }
}
