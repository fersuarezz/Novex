package giis.ips.controller.team;

import giis.ips.domain.model.team.CoverageDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.team.TeamService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
@RequiresRole(Role.ADMIN)
public class TeamRestController {

    public record CoverageRequest(List<Long> employeeIds) {
        public CoverageRequest {
            employeeIds = employeeIds == null ? List.of() : List.copyOf(employeeIds);
        }
    }

    private final TeamService teamService;

    public TeamRestController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping("/coverage")
    public CoverageDto coverage(@RequestBody CoverageRequest request) {
        return teamService.calculateCoverage(request.employeeIds());
    }
}
