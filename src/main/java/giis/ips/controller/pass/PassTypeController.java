package giis.ips.controller.pass;

import giis.ips.controller.DateFormats;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.pass.PassService;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Locale;

@Controller
@RequestMapping("/pass-types")
@RequiresRole(Role.ADMIN)
public class PassTypeController {

    private static final String REDIRECT_LIST = "redirect:/pass-types";

    private final PassService passService;
    private final MessageSource messageSource;

    public PassTypeController(PassService passService, MessageSource messageSource) {
        this.passService = passService;
        this.messageSource = messageSource;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("passTypes", passService.getPassTypes());
        return "passes/types";
    }

    @PostMapping
    public String create(@RequestParam int uses, @RequestParam BigDecimal basePrice,
                         RedirectAttributes redirectAttributes, Locale locale) {
        try {
            passService.createPassType(uses, basePrice);
            ok(redirectAttributes, "pass.type.created", locale);
        } catch (ApplicationException e) {
            error(redirectAttributes, e, locale);
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            passService.deletePassType(id);
            ok(redirectAttributes, "pass.type.deleted", locale);
        } catch (ApplicationException e) {
            error(redirectAttributes, e, locale);
        }
        return REDIRECT_LIST;
    }

    private void ok(RedirectAttributes redirectAttributes, String code, Locale locale) {
        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage(code, null, locale));
    }

    private void error(RedirectAttributes redirectAttributes, ApplicationException e, Locale locale) {
        redirectAttributes.addFlashAttribute("error", messageSource.getMessage("error." + e.getKey(), DateFormats.localize(e.getArgs(), locale), locale));
    }
}
