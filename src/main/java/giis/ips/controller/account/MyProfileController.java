package giis.ips.controller.account;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.UpdateClientDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.client.ClientDataReportService;
import giis.ips.service.client.ClientService;
import giis.ips.service.client.ProfileReportRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

/**
 * "Mi perfil": el socio ve sus datos personales, los rectifica y puede darse de baja. Son sus derechos de acceso,
 * rectificación y supresión; los de empleados y administradores como tales quedan fuera.
 */
@Controller
@RequestMapping("/my-profile")
@RequiresRole(Role.CLIENT)
public class MyProfileController {

    private static final String VIEW = "account/profile";
    private static final String REDIRECT_PROFILE = "redirect:/my-profile";

    private final ClientService clientService;
    private final ClientDataReportService reportService;
    private final ProfileReportRenderer reportRenderer;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;
    private final Clock clock;
    private final int invoiceRetentionYears;

    public MyProfileController(ClientService clientService, ClientDataReportService reportService,
                               ProfileReportRenderer reportRenderer, ProfileSession profileSession,
                               MessageSource messageSource, Clock clock,
                             @Value("${retention.invoices-years}") int invoiceRetentionYears) {
        this.clientService = clientService;
        this.reportService = reportService;
        this.reportRenderer = reportRenderer;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
        this.clock = clock;
        this.invoiceRetentionYears = invoiceRetentionYears;
    }

    @GetMapping
    public String profile(Model model) throws NotFoundException {
        model.addAttribute("profile", clientService.getProfile(currentClientId()));
        model.addAttribute("today", LocalDate.now(clock));
        return VIEW;
    }

    /**
     * PDF con todos los datos personales del socio y cómo se usan (derecho de acceso).
     */
    @GetMapping("/report")
    public ResponseEntity<byte[]> report(Locale locale) throws ApplicationException {
        byte[] pdf = reportRenderer.render(reportService.getReport(currentClientId()), locale);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("mis-datos.pdf").build().toString())
                .body(pdf);
    }

    @PostMapping
    public String update(@RequestParam String nif,
                         @RequestParam String name,
                         @RequestParam String surname,
                         @RequestParam String email,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
                         @RequestParam String iban,
                         @RequestParam(defaultValue = "false") boolean acceptsCommunications,
                         Model model, RedirectAttributes redirectAttributes, Locale locale) {
        long clientId = currentClientId();
        try {
            clientService.updateProfile(clientId, new UpdateClientDto(nif, name, surname, email, birthDate, iban,
                    acceptsCommunications));
        } catch (ApplicationException e) {
            model.addAttribute("error", message(e, locale));
            // Se vuelve a mostrar lo escrito, para corregirlo
            model.addAttribute("profile", new ClientProfileDto(clientId, nif, name, surname, email, birthDate, iban,
                    acceptsCommunications));
            model.addAttribute("today", LocalDate.now(clock));
            return VIEW;
        }
        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage("account.profile.updated", null, locale));
        return REDIRECT_PROFILE;
    }

    /**
     * Da de baja al socio y cierra su sesión. Si no puede, por tener recibos sin cobrar o reservas por venir, se queda
     * en su perfil con el motivo.
     */
    @PostMapping("/delete")
    public String delete(RedirectAttributes redirectAttributes, Locale locale) {
        try {
            clientService.deleteAccount(currentClientId());
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("mensajeError", message(e, locale));
            return REDIRECT_PROFILE;
        }
        profileSession.logout();
        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage("account.deleted", null, locale));
        return "redirect:/login";
    }

    private long currentClientId() {
        return profileSession.getCurrentUser().orElseThrow().id();
    }

    /**
     * Años que se conservan el nombre y NIF de los recibos tras la baja, para mostrarlos en los textos.
     */
    @ModelAttribute("invoiceRetentionYears")
    public int invoiceRetentionYears() {
        return invoiceRetentionYears;
    }

    private String message(ApplicationException e, Locale locale) {
        return messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale);
    }
}
