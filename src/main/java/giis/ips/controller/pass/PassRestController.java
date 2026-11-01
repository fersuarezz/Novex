package giis.ips.controller.pass;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassPurchaseDto;
import giis.ips.domain.model.pass.PassPurchaseDto.Discount;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.pass.PassService;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/passes")
@RequiresRole(Role.CLIENT)
public class PassRestController {

    private final PassService passService;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;

    public PassRestController(PassService passService, ProfileSession profileSession, MessageSource messageSource) {
        this.passService = passService;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
    }

    @PostMapping("/price")
    public PassPurchaseDto consultPrice(@RequestBody List<NewPassDto> passes, Locale locale) throws ApplicationException {
        PassPurchaseDto purchase = passService.consultPrice(currentClientId(), passes);

        // El servicio deja en la descripción el código de mensaje
        List<Discount> discounts = purchase.discounts().stream()
                .map(d -> new Discount(messageSource.getMessage(d.description(), null, locale), d.percent(), d.amount()))
                .toList();
        return new PassPurchaseDto(purchase.passes(), purchase.subtotal(), discounts, purchase.total());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse buy(@RequestBody List<NewPassDto> passes, Locale locale) throws ApplicationException {
        PassPurchaseDto purchase = passService.buyPasses(currentClientId(), passes);
        return new MessageResponse(messageSource.getMessage("pass.bought",
                new Object[]{purchase.passes().size(), purchase.total()}, locale));
    }

    private long currentClientId() throws ForbiddenException {
        return profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"))
                .id();
    }
}
