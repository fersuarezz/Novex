package giis.ips.controller.pass;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.pass.PassService;
import jakarta.validation.Valid;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/pass-types")
@RequiresRole(Role.ADMIN)
public class PassTypeRestController {

    private final PassService passService;
    private final MessageSource messageSource;

    public PassTypeRestController(PassService passService, MessageSource messageSource) {
        this.passService = passService;
        this.messageSource = messageSource;
    }

    @PutMapping("/{id}")
    public MessageResponse update(@PathVariable long id, @Valid @RequestBody PassTypeRequest request, Locale locale)
            throws ApplicationException {
        passService.updatePassType(id, request.uses(), request.basePrice());
        return new MessageResponse(messageSource.getMessage("pass.type.updated", null, locale));
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@PathVariable long id, Locale locale) throws ApplicationException {
        passService.deletePassType(id);
        return new MessageResponse(messageSource.getMessage("pass.type.deleted", null, locale));
    }
}
