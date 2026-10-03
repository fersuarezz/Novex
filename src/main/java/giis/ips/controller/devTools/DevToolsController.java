package giis.ips.controller.devTools;

import giis.ips.controller.profile.RequiresRole;
import giis.ips.domain.model.user.Role;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dev-tools")
@RequiresRole(Role.ADMIN)
public class DevToolsController {

    @GetMapping
    public String index() {
        return "devtools/index";
    }

}
