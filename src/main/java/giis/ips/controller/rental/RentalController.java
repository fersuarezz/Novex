package giis.ips.controller.rental;

import giis.ips.config.ClubHours;
import giis.ips.controller.DateFormats;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.rental.RentalService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Vista «Empresa externa»: el administrador alquila instalaciones a empresas y revisa sus fianzas.
 */
@Controller
@RequestMapping("/rentals")
@RequiresRole(Role.ADMIN)
public class RentalController {

    private static final String VIEW_LIST = "rentals/index";
    private static final String VIEW_FORM = "rentals/new";
    private static final String REDIRECT_LIST = "redirect:/rentals";

    private final RentalService rentalService;
    private final ClubHours clubHours;
    private final MessageSource messageSource;
    private final Clock clock;

    public RentalController(RentalService rentalService, ClubHours clubHours, MessageSource messageSource,
                            Clock clock) {
        this.rentalService = rentalService;
        this.clubHours = clubHours;
        this.messageSource = messageSource;
        this.clock = clock;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("rentals", rentalService.listRentals());
        model.addAttribute("today", LocalDate.now(clock));
        return VIEW_LIST;
    }

    @GetMapping("/new")
    public String newRental(Model model) {
        return showForm(model, RentalForm.empty());
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("rental") RentalForm form, BindingResult binding, Model model,
                         RedirectAttributes redirectAttributes, Locale locale) {
        if (binding.hasErrors()) {
            model.addAttribute("error", messageSource.getMessage("rental.form.invalid", null, locale));
            return showForm(model, form);
        }
        NewRentalDto rental = form.toNewRental();
        RentalQuoteDto paid;
        try {
            paid = rentalService.rent(rental);
        } catch (ApplicationException e) {
            model.addAttribute("error", errorMessage(e, locale));
            return showForm(model, form);
        }
        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage("rental.created",
                new Object[]{rental.companyName().strip(), DateFormats.date(rental.date(), locale),
                        money(paid.total(), locale)}, locale));
        return REDIRECT_LIST;
    }

    /**
     * Revisa la fianza: con {@code approve} se da el visto bueno y se devuelve entera; si no, se descuenta
     * {@code deduction}.
     */
    @PostMapping("/{id}/deposit")
    public String resolveDeposit(@PathVariable long id, @RequestParam(defaultValue = "false") boolean approve,
                                 @RequestParam(required = false) BigDecimal deduction,
                                 RedirectAttributes redirectAttributes, Locale locale) {
        try {
            RentalDto rental = rentalService.resolveDeposit(id, approve ? BigDecimal.ZERO : deduction);
            String code = rental.depositDeduction().signum() == 0 ? "rental.deposit.returned" : "rental.deposit.deducted";
            redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage(code,
                    new Object[]{rental.companyName(), money(rental.depositReturned(), locale),
                            money(rental.depositDeduction(), locale)}, locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("mensajeError", errorMessage(e, locale));
        }
        return REDIRECT_LIST;
    }

    private String showForm(Model model, RentalForm form) {
        model.addAttribute("rental", form);
        model.addAttribute("facilities", rentalService.listRentableFacilities());
        model.addAttribute("firstDate", rentalService.firstRentableDate());
        model.addAttribute("openingHours", clubHours);
        return VIEW_FORM;
    }

    private String errorMessage(ApplicationException e, Locale locale) {
        return messageSource.getMessage("error." + e.getKey(), DateFormats.localize(e.getArgs(), locale), locale);
    }

    private static String money(BigDecimal amount, Locale locale) {
        return String.format(locale, "%,.2f €", amount);
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }
}
