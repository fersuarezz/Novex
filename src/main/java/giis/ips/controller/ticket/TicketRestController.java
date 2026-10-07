package giis.ips.controller.ticket;

import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/tickets")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class TicketRestController {

}
