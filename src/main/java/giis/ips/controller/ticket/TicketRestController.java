package giis.ips.controller.ticket;

import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@RequiresRole({Role.ADMIN, Role.EMPLOYEE})
public class TicketRestController {

}
