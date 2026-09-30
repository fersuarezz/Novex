package giis.ips.controller.devTools;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dev-tools")
public class DevToolsController {

    @GetMapping
    public String index() {
        return "devtools/index";
    }

}
