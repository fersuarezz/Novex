package giis.ips.controller.ticket;

import giis.ips.config.WebConfig;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketFilter;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.controller.ticket.dto.NewCommentDto;
import giis.ips.controller.ticket.dto.NewRepairOrderDto;
import giis.ips.controller.ticket.dto.RepairPreviewDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.employee.EmployeeService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.ticket.TicketService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;


@Controller
@RequestMapping("/tickets")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class TicketController {
    static final List<Integer> PAGE_SIZES = List.of(WebConfig.DEFAULT_PAGE_SIZE, 25, WebConfig.MAX_PAGE_SIZE);

    private final TicketService ticketService;
    private final FacilityService facilityService;
    private final EmployeeService employeeService;
    private final ProfileSession profileSession;
    private final Clock clock;

    public TicketController(TicketService ticketService, FacilityService facilityService,
                            EmployeeService employeeService, ProfileSession profileSession, Clock clock){
        this.ticketService = ticketService;
        this.facilityService = facilityService;
        this.employeeService = employeeService;
        this.profileSession = profileSession;
        this.clock = clock;
    }

    @PostMapping("/new")
    public String newTicket(@Valid @ModelAttribute("dto") NewTicketDto dto, BindingResult result, Model model) throws ForbiddenException {
        if (result.hasErrors()) return showTicketForm(model);

        long employeeId = getEmployeeId();
        try {
            long id = ticketService.report(employeeId, dto);
            return "redirect:/tickets/" + id;
        } catch (ValidationException e) {
            result.reject("error." + e.getKey(), e.getArgs(), null);
            return showTicketForm(model);
        }
    }

    @GetMapping("/new")
    public String newTicketForm(Model model){
        model.addAttribute("dto", new NewTicketDto(null, null, null, null));
        return showTicketForm(model);
    }

    private String showTicketForm(Model model){
        model.addAttribute("ticketTypes", TicketType.values());
        model.addAttribute("facilities", facilityService.listFacilities());
        return "tickets/new";
    }

    @GetMapping
    public String getTickets(@ModelAttribute("filter") TicketFilter filter, Pageable pageable, Model model) throws ForbiddenException {
        long employeeId = getEmployeeId();

        Page<TicketDto> ticketPage = ticketService.getTicketsPageVisibleTo(employeeId, filter, pageable);
        model.addAttribute("tickets", ticketPage.getContent());
        model.addAttribute("ticketTypes", TicketType.values());
        model.addAttribute("employees", employeeService.getAllActiveEmployees());
        model.addAttribute("ticketPage", ticketPage);
        model.addAttribute("ticketsInRepair", ticketService.getTicketIdsInRepair());
        model.addAttribute("pageSizes", PAGE_SIZES);
        model.addAttribute("facilityNames", facilityService.listFacilities().stream()
                .collect(Collectors.toMap(FacilityDto::id, FacilityDto::name)));

        return "tickets/index";
    }

    @GetMapping("/{id}")
    public String getEventsFromTicket(@PathVariable long id, Model model) throws ForbiddenException, NotFoundException {
        model.addAttribute("dto", new NewCommentDto(null));
        return showTicketDetail(id, model);
    }

    @PostMapping("/{id}/comment")
    public String comment(@PathVariable long id, @Valid @ModelAttribute("dto") NewCommentDto dto, BindingResult result, Model model) throws ForbiddenException, NotFoundException, ValidationException {
        if (result.hasErrors()) return showTicketDetail(id, model);

        long employeeId = getEmployeeId();

        ticketService.comment(employeeId, id, dto.comment());

        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/close")
    public String close(@PathVariable long id, @Valid @ModelAttribute("dto") NewCommentDto dto, BindingResult result, Model model) throws ForbiddenException, NotFoundException, ValidationException {
        if (result.hasErrors()) return showTicketDetail(id, model);

        long employeeId = getEmployeeId();

        ticketService.close(employeeId, id, dto.comment());

        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/request-info")
    public String requestInfo(@PathVariable long id, @Valid @ModelAttribute("dto") NewCommentDto dto, BindingResult result, Model model) throws ForbiddenException, NotFoundException, ValidationException {
        if (result.hasErrors()) return showTicketDetail(id, model);

        long employeeId = getEmployeeId();

        ticketService.requestInfo(employeeId, id, dto.comment());

        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/repair")
    public String openRepairOrder(@PathVariable long id, @ModelAttribute NewRepairOrderDto dto,
                                  RedirectAttributes redirectAttributes) throws ForbiddenException, NotFoundException {
        try {
            ticketService.openRepairOrder(getEmployeeId(), id, dto.startsAt(), dto.estimatedHours(), dto.actions());
        } catch (ValidationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/repair/preview")
    @ResponseBody
    public ResponseEntity<RepairPreviewDto> previewOpenRepairOrder(@PathVariable long id,
                                                                   @ModelAttribute NewRepairOrderDto dto)
            throws ForbiddenException, NotFoundException {
        try {
            int cancelled = ticketService.previewOpenRepairOrder(getEmployeeId(), id, dto.startsAt(),
                    dto.estimatedHours(), dto.actions());
            return ResponseEntity.ok(new RepairPreviewDto(cancelled));
        } catch (ValidationException e) {
            return ResponseEntity.unprocessableEntity().build();
        }
    }

    @PostMapping("/{id}/repair/extend/preview")
    @ResponseBody
    public ResponseEntity<RepairPreviewDto> previewExtendRepairOrder(@PathVariable long id,
                                                                     @RequestParam Integer estimatedHours)
            throws ForbiddenException, NotFoundException {
        try {
            int cancelled = ticketService.previewExtendRepairOrder(getEmployeeId(), id, estimatedHours);
            return ResponseEntity.ok(new RepairPreviewDto(cancelled));
        } catch (ValidationException e) {
            return ResponseEntity.unprocessableEntity().build();
        }
    }

    @PostMapping("/{id}/repair/extend")
    public String extendRepairOrder(@PathVariable long id, @RequestParam Integer estimatedHours,
                                    RedirectAttributes redirectAttributes) throws ForbiddenException, NotFoundException {
        try {
            ticketService.extendRepairOrder(getEmployeeId(), id, estimatedHours);
        } catch (ValidationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/repair/close")
    public String closeRepairOrder(@PathVariable long id, RedirectAttributes redirectAttributes)
            throws ForbiddenException, NotFoundException {
        try {
            ticketService.closeRepairOrder(getEmployeeId(), id);
        } catch (ValidationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/tickets/" + id;
    }

    @RequiresRole(Role.ADMIN)
    @PostMapping("/{id}/admin/reassign")
    public String adminReassign(@PathVariable long id, @RequestParam(required = false) Long assigneeId,
                                RedirectAttributes redirectAttributes) throws ForbiddenException, NotFoundException {
        try {
            ticketService.adminReassign(getEmployeeId(), id, assigneeId);
        } catch (ValidationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/tickets/" + id;
    }

    @RequiresRole(Role.ADMIN)
    @PostMapping("/{id}/admin/status")
    public String adminChangeStatus(@PathVariable long id, @RequestParam TicketStatus status,
                                    RedirectAttributes redirectAttributes) throws ForbiddenException, NotFoundException {
        try {
            ticketService.adminChangeStatus(getEmployeeId(), id, status);
        } catch (ValidationException e) {
            redirectAttributes.addFlashAttribute("errorKey", "error." + e.getKey());
        }
        return "redirect:/tickets/" + id;
    }

    private String showTicketDetail(long id, Model model) throws ForbiddenException, NotFoundException {
        long employeeId = getEmployeeId();

        TicketDetailDto detail = ticketService.getEventsFromTicket(employeeId, id);

        model.addAttribute("ticketId", id);
        model.addAttribute("ticketType", detail.ticket().type());
        model.addAttribute("facilityName", detail.facilityName());
        model.addAttribute("ticketStatus", detail.ticket().status());
        model.addAttribute("isAssignee", Long.valueOf(employeeId).equals(detail.ticket().assigneeId()));
        model.addAttribute("events", detail.events());
        model.addAttribute("repairOrder", ticketService.getCurrentRepairOrder(id).orElse(null));
        model.addAttribute("inRepair", ticketService.getTicketIdsInRepair().contains(id));
        model.addAttribute("repairDefaultStart", LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES));
        model.addAttribute("users", detail.users());

        model.addAttribute("assigneeId", detail.ticket().assigneeId());
        model.addAttribute("employees", detail.assignableEmployees());
        model.addAttribute("ticketStatuses", TicketStatus.values());

        return "tickets/events";
    }

    private long getEmployeeId() throws ForbiddenException {
        return profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"))
                .id();
    }
}
