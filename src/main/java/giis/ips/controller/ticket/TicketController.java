package giis.ips.controller.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.controller.ticket.dto.NewCommentDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.ticket.TicketService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;

import java.util.List;
import java.util.stream.Collectors;


@Controller
@RequestMapping("/tickets")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class TicketController {

    private final TicketService ticketService;
    private final FacilityService facilityService;
    private final ProfileSession profileSession;

    public TicketController(TicketService ticketService, FacilityService facilityService, ProfileSession profileSession){
        this.ticketService = ticketService;
        this.facilityService = facilityService;
        this.profileSession = profileSession;
    }

    @PostMapping("/new")
    public String newTicket(@Valid @ModelAttribute("dto") NewTicketDto dto, BindingResult result, Model model) throws ForbiddenException, ValidationException {
        if (result.hasErrors()) return showForm(model);

        long employeeId = getEmployeeId();
        long id = ticketService.report(employeeId, dto);

        return "redirect:/tickets/" + id;
    }

    @GetMapping("/new")
    public String newTicketForm(Model model){
        model.addAttribute("dto", new NewTicketDto(null, null, null, null));
        return showForm(model);
    }

    private String showForm(Model model){
        model.addAttribute("ticketTypes", TicketType.values());
        model.addAttribute("facilities", facilityService.listFacilities());
        return "tickets/new";
    }

    @GetMapping
    public String getTickets(Model model) throws ForbiddenException {
        long employeeId = getEmployeeId();

        model.addAttribute("tickets", ticketService.getTicketsVisibleTo(employeeId));
        model.addAttribute("facilityNames", facilityService.listFacilities().stream()
                .collect(Collectors.toMap(FacilityDto::id, FacilityDto::name)));

        return "tickets/index";
    }

    @GetMapping("/{id}")
    public String getEventsFromTicket(@PathVariable long id, Model model) throws ForbiddenException, NotFoundException {
        long employeeId = getEmployeeId();

        List<TicketEventDto> events = ticketService.getEventsFromTicket(employeeId, id);

        model.addAttribute("ticketId", id);
        model.addAttribute("events", events);
        model.addAttribute("users", ticketService.getUsersInEvents(events));

        return "tickets/events";
    }

    @PostMapping("/comment")
    public String comment(@Valid @ModelAttribute("dto")NewCommentDto dto, BindingResult result) throws ForbiddenException, NotFoundException, ValidationException {
        if (result.hasErrors()) return "redirect:/tickets";

        long employeeId = getEmployeeId();

        ticketService.comment(employeeId, dto.ticketId(), dto.comment());

        return "redirect:/tickets/" + dto.ticketId();
    }

    private long getEmployeeId() throws ForbiddenException {
        return profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"))
                .id();
    }
}
