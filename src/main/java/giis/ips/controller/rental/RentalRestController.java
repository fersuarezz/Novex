package giis.ips.controller.rental;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.user.Role;
import giis.ips.security.RequiresRole;
import giis.ips.service.rental.RentalService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/rentals")
@RequiresRole(Role.ADMIN)
public class RentalRestController {

    private final RentalService rentalService;

    public RentalRestController(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    /**
     * Lo que costaría alquilar la instalación ese día; el formulario lo consulta según se elige. Si no se puede
     * alquilar responde 400 con el motivo.
     */
    @GetMapping("/quote")
    public QuoteResponse quote(@RequestParam long facilityId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date)
            throws ApplicationException {
        return QuoteResponse.of(rentalService.quote(facilityId, date));
    }

    @GetMapping("/date-check")
    public ResponseEntity<Void> checkDate(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date)
            throws ApplicationException {
        rentalService.checkDate(date);
        return ResponseEntity.noContent().build();
    }

    /**
     * El presupuesto con sus totales, que el record del dominio calcula pero no serializa.
     */
    public record QuoteResponse(
            BigDecimal price,
            int affectedBookings,
            BigDecimal usePrice,
            BigDecimal usesCharge,
            BigDecimal deposit,
            BigDecimal rentalTotal,
            BigDecimal total
    ) {
        static QuoteResponse of(RentalQuoteDto quote) {
            return new QuoteResponse(quote.price(), quote.affectedBookings(), quote.usePrice(),
                    quote.usesCharge(), quote.deposit(), quote.rentalTotal(), quote.total());
        }
    }
}
