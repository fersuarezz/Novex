package giis.ips.controller.devTools;

import giis.ips.model.exceptions.DevToolsException;
import giis.ips.service.devTools.DevToolsService;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

@Controller
@RequestMapping("/dev-tools")
public class DevToolsController {

    private final MessageSource messageSource;
    private final DevToolsService devToolsService;

    public DevToolsController(MessageSource messageSource, DevToolsService devToolsService) {
        this.messageSource = messageSource;
        this.devToolsService = devToolsService;
    }

    @GetMapping
    public String index() {
        return "devtools/index";
    }

    @PostMapping("/reset")
    public String reset(RedirectAttributes redirectAttributes, Locale locale) throws DevToolsException {
        devToolsService.resetSchema();
        redirectAttributes.addFlashAttribute("mensaje", messageSource.getMessage("devtools.reset.ok", null, locale));
        redirectAttributes.addFlashAttribute("tipo", "ok");
        return "redirect:/dev-tools";
    }

    @PostMapping("/load")
    public String load(RedirectAttributes redirectAttributes, Locale locale) throws DevToolsException {
        devToolsService.loadInitialData();
        redirectAttributes.addFlashAttribute("mensaje", messageSource.getMessage("devtools.load.ok", null, locale));
        redirectAttributes.addFlashAttribute("tipo", "ok");
        return "redirect:/dev-tools";
    }
}
