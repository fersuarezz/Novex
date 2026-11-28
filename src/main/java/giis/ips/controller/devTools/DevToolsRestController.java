package giis.ips.controller.devTools;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DevToolsException;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.security.LoginMode;
import giis.ips.security.LoginSettings;
import giis.ips.service.devTools.DevToolsService;
import giis.ips.service.facility.FacilityService;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/dev-tools")
public class DevToolsRestController {

    private final MessageSource messageSource;
    private final DevToolsService devToolsService;
    private final FacilityService facilityService;
    private final LoginSettings loginSettings;

    public DevToolsRestController(MessageSource messageSource, DevToolsService devToolsService,
                                  FacilityService facilityService, LoginSettings loginSettings) {
        this.messageSource = messageSource;
        this.devToolsService = devToolsService;
        this.facilityService = facilityService;
        this.loginSettings = loginSettings;
    }

    @PostMapping("/reset")
    public Map<String, String> reset(Locale locale) throws DevToolsException {
        devToolsService.resetSchema();
        return Map.of("mensaje", messageSource.getMessage("devtools.reset.ok", null, locale));
    }

    /**
     * @param dataSet los datos de un desarrollador que se cargan encima de los generales; vacío o sin él, solo los generales
     */
    @PostMapping("/load")
    public Map<String, String> load(@RequestParam(required = false) String dataSet, Locale locale)
            throws ApplicationException {
        if (dataSet == null || dataSet.isBlank()) {
            devToolsService.loadInitialData(null);
            return Map.of("mensaje", messageSource.getMessage("devtools.load.ok", null, locale));
        }
        devToolsService.loadInitialData(dataSet);
        return Map.of("mensaje", messageSource.getMessage("devtools.load.dataSetOk", new Object[]{dataSet}, locale));
    }

    /**
     * Cómo se entra en la aplicación: con el desplegable de perfiles (sin contraseña) o con el inicio de sesión normal.
     * Vale para todos los usuarios y se pierde al reiniciar.
     */
    @PostMapping("/login-mode")
    public Map<String, String> loginMode(@RequestParam LoginMode mode, Locale locale) {
        loginSettings.setMode(mode);
        return Map.of("mensaje", messageSource.getMessage("devtools.loginMode.ok." + mode, null, locale));
    }

    /**
     * Las instalaciones y sus tipos no se gestionan desde la aplicación: se dan de alta aquí para probar.
     */
    @PostMapping("/facility-types")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse createFacilityType(@RequestBody FacilityTypeDto type, Locale locale)
            throws ApplicationException {
        facilityService.createFacilityType(type);
        return new MessageResponse(messageSource.getMessage("devtools.facilityType.created",
                new Object[]{type.name()}, locale));
    }

    @PostMapping("/facilities")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse createFacility(@RequestBody NewFacilityDto facility, Locale locale)
            throws ApplicationException {
        facilityService.createFacility(facility);
        return new MessageResponse(messageSource.getMessage("devtools.facility.created",
                new Object[]{facility.name()}, locale));
    }
}
