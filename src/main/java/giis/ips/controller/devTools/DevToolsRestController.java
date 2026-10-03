package giis.ips.controller.devTools;

import giis.ips.controller.profile.RequiresRole;
import giis.ips.domain.exception.DevToolsException;
import giis.ips.domain.model.user.Role;
import giis.ips.service.devTools.DevToolsService;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/dev-tools")
@RequiresRole(Role.ADMIN)
public class DevToolsRestController {

    private final MessageSource messageSource;
    private final DevToolsService devToolsService;

    public DevToolsRestController(MessageSource messageSource, DevToolsService devToolsService) {
        this.messageSource = messageSource;
        this.devToolsService = devToolsService;
    }

    @PostMapping("/reset")
    public Map<String, String> reset(Locale locale) throws DevToolsException {
        devToolsService.resetSchema();
        return Map.of("mensaje", messageSource.getMessage("devtools.reset.ok", null, locale));
    }

    @PostMapping("/load")
    public Map<String, String> load(Locale locale) throws DevToolsException {
        devToolsService.loadInitialData();
        return Map.of("mensaje", messageSource.getMessage("devtools.load.ok", null, locale));
    }
}
