package giis.ips.controller.booking;

import giis.ips.domain.model.booking.CancellationPolicy;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.model.booking.BookingCancellation;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.booking.BookingService;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

/**
 * Reservas del socio en dos vistas: sus reservas, que puede cancelar, con las instalaciones que se pueden reservar, y
 * el formulario para reservar una de ellas. En las instalaciones de uso colectivo el resto del grupo se añade por DNI, para no
 * mostrar la lista de socios.
 */
@Controller
@RequestMapping("/my-bookings")
@RequiresRole(Role.CLIENT)
public class ClientBookingController {

    private static final String LIST_VIEW = "bookings/mine";
    private static final String NEW_VIEW = "bookings/new";
    private static final String REDIRECT_LIST = "redirect:/my-bookings";

    private final BookingService bookingService;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;
    private final Clock clock;
    private final CancellationPolicy cancellationPolicy;

    public ClientBookingController(BookingService bookingService, ProfileSession profileSession,
                                   MessageSource messageSource, Clock clock, CancellationPolicy cancellationPolicy) {
        this.bookingService = bookingService;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
        this.clock = clock;
        this.cancellationPolicy = cancellationPolicy;
    }

    /**
     * Reservas del socio e instalaciones que se pueden reservar.
     */
    @GetMapping
    public String list(Model model) {
        long clientId = currentClientId();
        BookingFormData form = bookingService.formData(clientId, null, null, null);
        model.addAttribute("form", form);
        model.addAttribute("cancellations", form.cancellations());
        model.addAttribute("upcoming", bookingService.listMine(clientId));
        model.addAttribute("now", LocalDateTime.now(clock));
        return LIST_VIEW;
    }

    /**
     * Formulario para reservar una instalación. Al cambiar el día o la duración se vuelve a pedir para recalcular
     * las horas libres.
     */
    @GetMapping("/new")
    public String newBooking(@RequestParam(required = false) Long facilityId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(required = false) Integer hours,
                             Model model) {
        return showForm(model, new Selection(facilityId, date, hours, null, List.of()));
    }

    @PostMapping
    public String book(@RequestParam long facilityId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(defaultValue = "1") int hours,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
                       @RequestParam(required = false) List<String> partnerNifs,
                       Model model, RedirectAttributes redirectAttributes, Locale locale) {
        NewBookingDto booking = new NewBookingDto(facilityId, time == null ? null : date.atTime(time), partnerNifs, hours);
        Selection selection = new Selection(facilityId, date, hours, time, booking.partnerNifs());
        try {
            bookingService.book(currentClientId(), booking);
        } catch (BookingMembersException e) {
            model.addAttribute("ownProblems", e.getBookerProblems());
            model.addAttribute("partnerProblems", e.getPartnerProblems());
            return showForm(model, selection);
        } catch (ApplicationException e) {
            model.addAttribute("error", messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale));
            return showForm(model, selection);
        }
        redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage(
                booking.partnerNifs().isEmpty() ? "booking.created" : "booking.created.group", null, locale));
        return REDIRECT_LIST;
    }

    /**
     * El socio cancela una reserva suya. Se vuelve a la lista con lo que ha pasado: cancelada (con o sin devolución
     * del uso), pedida porque el grupo no llega sin él al aforo mínimo o cancelada la de todo el grupo.
     */
    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable long id, RedirectAttributes redirectAttributes, Locale locale) {
        try {
            BookingCancellation result = bookingService.cancel(currentClientId(), id);
            String code = "booking.cancel.done." + result.outcome() + (result.refunded() ? ".refund" : ".noRefund");
            redirectAttributes.addFlashAttribute("mensajeOk", messageSource.getMessage(code,
                    new Object[]{cancellationPolicy.refundNotice().toHours()}, locale));
            // Si le ha penalizado, la lista lo muestra en su propio panel
        } catch (ApplicationException e) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale));
        }
        return REDIRECT_LIST;
    }

    /**
     * Añade al grupo el socio con el DNI escrito, o quita al indicado en {@code remove}, sin perder el resto de lo
     * elegido en el formulario.
     */
    @PostMapping("/partners")
    public String editPartners(@RequestParam long facilityId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam(defaultValue = "1") int hours,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
                               @RequestParam(required = false) List<String> partnerNifs,
                               @RequestParam(required = false) String nif,
                               @RequestParam(required = false) String remove,
                               Model model, Locale locale) {
        List<String> group = partnerNifs;
        if (remove != null) {
            group = bookingService.removePartner(partnerNifs, remove);
        } else {
            try {
                group = bookingService.addPartner(currentClientId(), partnerNifs, nif);
            } catch (ApplicationException e) {
                model.addAttribute("partnerError", messageSource.getMessage("error." + e.getKey(), e.getArgs(), locale));
                model.addAttribute("nif", nif);
            }
        }
        return showForm(model, new Selection(facilityId, date, hours, time, group));
    }

    /**
     * Pinta el formulario con lo que devuelve el servicio; aquí no se filtra ni se calcula nada. Si la instalación no
     * existe o no se puede reservar, se vuelve a la lista.
     */
    private String showForm(Model model, Selection selection) {
        BookingFormData form = bookingService.formData(currentClientId(), selection.facilityId(), selection.date(),
                selection.hours());
        if (form.facility() == null)
            return REDIRECT_LIST;
        model.addAttribute("form", form);
        model.addAttribute("facility", form.facility());
        model.addAttribute("date", form.date());
        model.addAttribute("hours", form.hours());
        model.addAttribute("slots", form.slots());
        model.addAttribute("time", selection.time());
        model.addAttribute("partners", bookingService.findPartners(selection.partnerNifs()));
        model.addAttribute("today", LocalDate.now(clock));
        return NEW_VIEW;
    }

    private long currentClientId() {
        return profileSession.getCurrentUser().orElseThrow().id();
    }

    /**
     * Lo elegido en el formulario, para volver a mostrarlo.
     */
    private record Selection(Long facilityId, LocalDate date, Integer hours, LocalTime time, List<String> partnerNifs) {
    }
}
