package giis.ips.controller.facility;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.facility.FacilityService;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/facilities")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class FacilityRestController {

    private final FacilityService facilityService;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;

    public FacilityRestController(FacilityService facilityService, ProfileSession profileSession, MessageSource messageSource) {
        this.facilityService = facilityService;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
    }

    @PostMapping("/{id}/measurements")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> registerMeasurement(
            @PathVariable long id,
            @Valid @RequestBody NewPoolMeasurementDto measurement,
            Locale locale
    ) throws ApplicationException {
        UserDto user = profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"));

        Optional<Long> ticketId = facilityService.registerMeasurement(id, user.id(), measurement);

        Map<String, String> respuesta = new HashMap<>();
        respuesta.put("mensaje", messageSource.getMessage("measurement.created", null, locale));
        ticketId.ifPresent(ticket -> respuesta.put("ticket",
                messageSource.getMessage("measurement.ticketCreated", new Object[]{String.valueOf(ticket)}, locale)));
        return respuesta;
    }
}
