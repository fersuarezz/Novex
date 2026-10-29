package giis.ips.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	/** La aplicación arranca contra las dev-tools; desde ahí se accede a la vista normal. */
	@GetMapping("/")
	public String root() {
		return "redirect:/dev-tools/database";
	}

	/** Al entrar en la aplicación se muestra el mapa de instalaciones. */
	@GetMapping("/home")
	public String index() {
		return "redirect:/map";
	}
}
