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
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

// TODO: repasar los criterios de aceptación de la HU 35913 (no estaban en el repositorio) y comprobar que el mapa
//  los cumple: estados que se muestran, filtros disponibles y qué reservas se enseñan en la ficha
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
                         Model model) throws ApplicationException {
        List<FacilityTypeDto> types = facilityService.getFacilityTypes();
        if (type != null && types.stream().noneMatch(t -> t.name().equals(type)))
            throw new ApplicationException("facility.unknownType");

        Optional<UserDto> user = profileSession.getCurrentUser();
        List<FacilityMapItemDto> items = user
                .map(u -> facilityMapService.getMap(u.id(), type, status))
                .orElse(List.of());

        model.addAttribute("items", items);
        model.addAttribute("types", types);
        model.addAttribute("selectedType", type);
        model.addAttribute("statuses", FacilityStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("clubHours", clubHours);
        model.addAttribute("dias", EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY));
        return "map/map";
    }
}
