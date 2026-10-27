package giis.ips.controller.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.facility.FacilityService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Controller
@RequestMapping("/facilities")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class FacilityController {

    private final FacilityService facilityService;
    private final ProfileSession profileSession;

    public FacilityController(FacilityService facilityService, ProfileSession profileSession) {
        this.facilityService = facilityService;
        this.profileSession = profileSession;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String type, Model model) throws ApplicationException {
        List<FacilityTypeDto> types = facilityService.getFacilityTypes();
        if (type != null && types.stream().noneMatch(t -> t.name().equals(type)))
            throw new ApplicationException("facility.unknownType");

        Optional<UserDto> user = profileSession.getCurrentUser();
        model.addAttribute("facilities", user
                .map(u -> facilityService.getFacilities(type, u.id()))
                .orElse(List.of()));
        model.addAttribute("selectedType", type);
        model.addAttribute("types", types);
        model.addAttribute("measurablePoolIds", user
                .map(u -> facilityService.getMeasurablePoolIds(u.id()))
                .orElse(Set.of()));
        return "facility/list";
    }

    @GetMapping("/{id}/measurements")
    public String measurements(@PathVariable long id, Model model) throws ApplicationException {
        Optional<UserDto> user = profileSession.getCurrentUser();
        model.addAttribute("facility", facilityService.getPool(id));
        model.addAttribute("measurements", facilityService.getMeasurementHistory(id, user.orElseThrow(
                () -> new ForbiddenException("forbidden")).id())
        );
        return "facility/measurements";
    }
}
