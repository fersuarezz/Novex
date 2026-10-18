package giis.ips.controller.absence;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.absence.*;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.absence.AbsenceRequestService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

@Controller
@RequestMapping("/absencerequest")
@RequiresRole(Role.EMPLOYEE)
public class AbsenceRequestController {

    private final AbsenceRequestService absenceRequestService;
    private final MessageSource messageSource;
    private final ProfileSession profileSession;
    private final Clock clock;

    public AbsenceRequestController(AbsenceRequestService absenceRequestService,
                                    MessageSource messageSource,
                                    ProfileSession profileSession,
                                    Clock clock) {
        this.absenceRequestService = absenceRequestService;
        this.messageSource = messageSource;
        this.profileSession = profileSession;
        this.clock = clock;
    }

    @GetMapping
    public String show(Model model) {
        return showPage(model);
    }

    private String showPage(Model model) {
        long userId = currentUserId();
        model.addAttribute("requests", absenceRequestService.listMine(userId));
        model.addAttribute("balances",
                absenceRequestService.balances(userId, AbsencePeriod.containing(LocalDate.now(clock))));
        return "absencerequest/index";
    }

    private long currentUserId() {
        return profileSession.getCurrentUser().orElseThrow().id();
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("absence") AbsenceRequestForm form,
                         BindingResult binding,
                         Model model,
                         RedirectAttributes redirectAttributes,
                         Locale locale) {

        if (binding.hasErrors()) {
            model.addAttribute("errorKey", "absencerequest.form.invalid");
            return showPage(model);
        }

        AbsenceRequestResult result;
        try {
            result = absenceRequestService.createAbsenceRequest(new NewAbsenceRequestDto(
                    form.type(), form.startDate(), form.endDate(), currentUserId()));
        } catch (ApplicationException e) {
            model.addAttribute("errorKey", "error." + e.getKey());
            return showPage(model);
        }

        if (result.status() == AbsenceStatus.REJECTED) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + result.reasonKey());
        } else {
            redirectAttributes.addFlashAttribute("mensajeOk",
                    messageSource.getMessage("absencerequest.created", null, locale));
        }
        return "redirect:/absencerequest";
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable long id, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            absenceRequestService.cancel(id, currentUserId());
            redirectAttributes.addFlashAttribute("mensajeOk",
                    messageSource.getMessage("absencerequest.cancelled", null, locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/absencerequest";
    }

    @RequiresRole(Role.ADMIN)
    @GetMapping("/pending")
    public String pending(Model model) {
        model.addAttribute("pending", absenceRequestService.listPending());
        return "absencerequest/pending";
    }

    @RequiresRole(Role.ADMIN)
    @PostMapping("/{id}/approve")
    public String approve(@PathVariable long id, @RequestParam(required = false) String reason,
                          RedirectAttributes redirectAttributes, Locale locale) {
        try {
            absenceRequestService.approve(id, currentUserId(), reason);
            redirectAttributes.addFlashAttribute("mensajeOk",
                    messageSource.getMessage("absences.approved", null, locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/absencerequest/pending";
    }

    @RequiresRole(Role.ADMIN)
    @PostMapping("/{id}/reject")
    public String reject(@PathVariable long id, @RequestParam(required = false) String reason,
                         RedirectAttributes redirectAttributes, Locale locale) {
        try {
            absenceRequestService.reject(id, currentUserId(), reason);
            redirectAttributes.addFlashAttribute("mensajeOk",
                    messageSource.getMessage("absences.rejected", null, locale));
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/absencerequest/pending";
    }

    @ModelAttribute
    public void addOptions(Model model) {
        model.addAttribute("tipos", AbsenceType.values());
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

}