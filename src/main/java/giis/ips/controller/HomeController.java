package giis.ips.controller;

import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Set;

@Controller
public class HomeController {

	private final ProfileSession profileSession;

	public HomeController(ProfileSession profileSession) {
		this.profileSession = profileSession;
	}

	/** La aplicación arranca en las devtools. */
	@GetMapping("/")
	public String root() {
		return "redirect:/dev-tools/database";
	}

	/**
	 * Al entrar en la aplicación se muestra el mapa de instalaciones. El auditor externo solo tiene acceso a su vista,
	 * así que entra directamente en ella.
	 */
	@GetMapping("/home")
	public String index() {
		Set<Role> roles = profileSession.getCurrentRoles();
		return roles.equals(Set.of(Role.AUDITOR)) ? "redirect:/audit" : "redirect:/map";
	}
}
