package giis.ips.controller.auditor;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.auditor.NewAuditorAccountDto;
import giis.ips.domain.model.auditor.UpdateAuditorAccountDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.auditor.AuditorAccountService;
import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Las cuentas de los auditores externos, que gestiona un administrador. La aplicación no las envía: muestra los datos
 * de acceso una vez para que el administrador se los mande al auditor por correo.
 */
@Controller
@RequestMapping("/auditors")
@RequiresRole(Role.ADMIN)
@RequiredArgsConstructor
public class AuditorAccountController {

    static final String LIST_VIEW = "auditors/index";
    private static final String REDIRECT_LIST = "redirect:/auditors";
    private static final NewAuditorAccountDto EMPTY_FORM = new NewAuditorAccountDto("", "", "", "", null);

    private final AuditorAccountService auditorAccountService;
    private final MessageSource messageSource;
    private final Clock clock;

    @GetMapping
    public String list(Model model) {
        return showList(model, EMPTY_FORM, null);
    }

    @PostMapping
    public String create(@RequestParam String nif,
                         @RequestParam String name,
                         @RequestParam String surname,
                         @RequestParam String email,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiresOn,
                         Model model, RedirectAttributes redirectAttributes, Locale locale) {
        NewAuditorAccountDto form = new NewAuditorAccountDto(nif, name, surname, email, expiresOn);
        try {
            // Solo en la página siguiente: la contraseña no se puede volver a consultar
            redirectAttributes.addFlashAttribute("issued", auditorAccountService.create(form));
        } catch (ApplicationException e) {
            model.addAttribute("formError", message(e, locale));
            return showList(model, form, null);
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}")
    public String update(@PathVariable long id,
                         @RequestParam String nif,
                         @RequestParam String name,
                         @RequestParam String surname,
                         @RequestParam String email,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiresOn,
                         Model model, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            auditorAccountService.update(id, new UpdateAuditorAccountDto(nif, name, surname, email, expiresOn));
            redirectAttributes.addFlashAttribute("ok", text("auditor.updated", locale));
        } catch (NotFoundException e) {
            redirectAttributes.addFlashAttribute("error", message(e, locale));
        } catch (ApplicationException e) {
            model.addAttribute("formError", message(e, locale));
            return showList(model, new NewAuditorAccountDto(nif, name, surname, email, expiresOn), id);
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/password")
    public String resetPassword(@PathVariable long id, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            redirectAttributes.addFlashAttribute("issued", auditorAccountService.resetPassword(id));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("error", message(e, locale));
        }
        return REDIRECT_LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            auditorAccountService.delete(id);
            redirectAttributes.addFlashAttribute("ok", text("auditor.deleted", locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("error", message(e, locale));
        }
        return REDIRECT_LIST;
    }

    /**
     * @param form   con lo que empieza la ventana de la cuenta; vuelve a lo escrito si no se ha podido guardar
     * @param formId la cuenta que se estaba editando; nulo si era una nueva
     */
    private String showList(Model model, NewAuditorAccountDto form, @Nullable Long formId) {
        model.addAttribute("accounts", auditorAccountService.list());
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("form", form);
        model.addAttribute("formId", formId);
        return LIST_VIEW;
    }

    private String message(ApplicationException e, Locale locale) {
        return messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale);
    }

    private String text(String key, Locale locale) {
        return messageSource.getMessage(key, null, locale);
    }
}
