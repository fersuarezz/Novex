package giis.ips.controller.account;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.client.NewClientDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.service.auditor.AuditorAccountService;
import giis.ips.service.client.ClientService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

/**
 * Las páginas públicas de las cuentas: entrar, salir y registrarse. Entran los socios y los auditores externos (con la
 * cuenta que les crea un administrador). Solo los socios se registran; al hacerlo entran directamente.
 */
@Controller
public class AccountController {

    private static final String LOGIN_VIEW = "account/login";
    private static final String REGISTER_VIEW = "account/register";
    private static final String REDIRECT_HOME = "redirect:/home";
    private static final String REDIRECT_LOGIN = "redirect:/login";

    private final ClientService clientService;
    private final AuditorAccountService auditorAccountService;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;
    private final Clock clock;
    private final int invoiceRetentionYears;

    public AccountController(ClientService clientService, AuditorAccountService auditorAccountService,
                             ProfileSession profileSession, MessageSource messageSource, Clock clock,
                             @Value("${retention.invoices-years}") int invoiceRetentionYears) {
        this.clientService = clientService;
        this.auditorAccountService = auditorAccountService;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
        this.clock = clock;
        this.invoiceRetentionYears = invoiceRetentionYears;
    }

    @GetMapping("/login")
    public String loginForm() {
        return LOGIN_VIEW;
    }

    @PostMapping("/login")
    public String login(@RequestParam String email, @RequestParam String password, Model model, Locale locale) {
        try {
            Optional<Long> auditorId = auditorAccountService.authenticate(email, password);
            if (auditorId.isPresent())
                profileSession.loginAsAuditor(auditorId.get());
            else
                profileSession.login(clientService.authenticate(email, password).id());
        } catch (ApplicationException e) {
            model.addAttribute("error", message(e, locale));
            model.addAttribute("email", email);
            return LOGIN_VIEW;
        }
        return REDIRECT_HOME;
    }

    @PostMapping("/logout")
    public String logout() {
        profileSession.logout();
        return REDIRECT_LOGIN;
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("today", LocalDate.now(clock));
        return REGISTER_VIEW;
    }

    @PostMapping("/register")
    public String register(@RequestParam String nif,
                           @RequestParam String name,
                           @RequestParam String surname,
                           @RequestParam String email,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthDate,
                           @RequestParam String iban,
                           @RequestParam String password,
                           @RequestParam String passwordConfirmation,
                           @RequestParam(defaultValue = "false") boolean acceptedTerms,
                           @RequestParam(defaultValue = "false") boolean acceptedCommunications,
                           Model model, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            UserDto user = clientService.register(new NewClientDto(nif, name, surname, email, birthDate, iban,
                    password, passwordConfirmation, acceptedTerms, acceptedCommunications));
            profileSession.login(user.id());
        } catch (ApplicationException e) {
            model.addAttribute("error", message(e, locale));
            // Se vuelve a mostrar lo escrito, salvo las contraseñas
            model.addAttribute("nif", nif);
            model.addAttribute("name", name);
            model.addAttribute("surname", surname);
            model.addAttribute("email", email);
            model.addAttribute("birthDate", birthDate);
            model.addAttribute("iban", iban);
            model.addAttribute("acceptedCommunications", acceptedCommunications);
            model.addAttribute("today", LocalDate.now(clock));
            return REGISTER_VIEW;
        }
        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage("account.registered", null, locale));
        return "redirect:/my-profile";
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
