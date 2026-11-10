package giis.ips.controller.map;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.map.FacilityMapItemDto;
import giis.ips.domain.model.facility.map.FacilityStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.facility.FacilityMapService;
import giis.ips.service.facility.FacilityService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/map")
@RequiresRole({Role.ADMIN,Role.EMPLOYEE,Role.CLIENT})
public class FacilityMapController {

    private final FacilityMapService facilityMapService;
    private final ProfileSession profileSession;
    private final FacilityService facilityService;
    private final ClubHours clubHours;


    public FacilityMapController(FacilityMapService facilityMapService, ProfileSession profileSession, FacilityService facilityService, ClubHours clubHours) {
        this.facilityMapService = facilityMapService;
        this.profileSession = profileSession;
        this.facilityService = facilityService;
        this.clubHours = clubHours;
    }

    @GetMapping
    public String getMap(@RequestParam(required = false) String type,
                         @RequestParam(required = false) FacilityStatus status,
                         @RequestParam(defaultValue = "false") boolean mine,
                         Model model) throws ApplicationException {
        List<FacilityTypeDto> types = facilityService.getFacilityTypes();
        if (type != null && types.stream().noneMatch(t -> t.name().equals(type)))
            throw new ApplicationException("facility.unknownType");

        Optional<UserDto> user = profileSession.getCurrentUser();
        List<FacilityMapItemDto> items = user
                .map(u -> facilityMapService.getMap(u.id(), type, status, mine,
                        profileSession.getCurrentRoles().contains(Role.ADMIN)))
                .orElse(List.of());

        model.addAttribute("items", items);
        model.addAttribute("types", types);
        model.addAttribute("selectedType", type);
        model.addAttribute("statuses", FacilityStatus.values());
        // "Reservada por ti" sale en la leyenda, pero no como filtro: para eso está el de "Mis reservas"
        model.addAttribute("filterStatuses", Arrays.stream(FacilityStatus.values())
                .filter(s -> s != FacilityStatus.MINE)
                .toList());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedMine", mine);
        model.addAttribute("clubHours", clubHours);
        model.addAttribute("dias", EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
        return "map/map";
    }
}
