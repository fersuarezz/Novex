package giis.ips.controller.team;

import giis.ips.controller.DateFormats;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.team.NewTeamDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.team.TeamService;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/teams")
@RequiresRole(Role.ADMIN)
public class TeamController {

    private static final String VIEW_FORM = "teams/new";

    private final TeamService teamService;
    private final MessageSource messageSource;

    public TeamController(TeamService teamService, MessageSource messageSource) {
        this.teamService = teamService;
        this.messageSource = messageSource;
    }

    @GetMapping
    public String getTeams(Model model) {
        model.addAttribute("teams", teamService.listTeams());
        return "teams/index";
    }

    @GetMapping("/new")
    public String newTeam(Model model) {
        return showForm(model, new NewTeamDto("", List.of(), List.of()));
    }

    @PostMapping
    public String createTeam(@Valid @ModelAttribute NewTeamDto team, Model model,
                             RedirectAttributes redirectAttributes, Locale locale) {
        try {
            teamService.createTeam(team);
        } catch (ValidationException e) {
            model.addAttribute("error", messageSource.getMessage("error." + e.getKey(), DateFormats.localize(e.getArgs(), locale), locale));
            return showForm(model, team);
        }
        redirectAttributes.addFlashAttribute("mensajeOk",
                messageSource.getMessage("team.created", new Object[] { team.name() }, locale));
        return "redirect:/teams";
    }

    private String showForm(Model model, NewTeamDto team) {
        model.addAttribute("team", team);
        model.addAttribute("employees", teamService.listAvailableEmployees());
        model.addAttribute("facilities", teamService.listAvailableFacilities());
        model.addAttribute("openingDays", teamService.openingDays());
        model.addAttribute("openingHours", teamService.openingHours());
        return VIEW_FORM;
    }
}
