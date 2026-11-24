package giis.ips.controller.rental;

import giis.ips.domain.model.rental.NewRentalDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Datos del formulario de alquiler. Los campos son nulos mientras no se rellenan, para poder volver a mostrar el
 * formulario a medias.
 */
public record RentalForm(
        @NotNull Long facilityId,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        String companyName,
        String companyEmail,
        String companyCif
) {
    public static RentalForm empty() {
        return new RentalForm(null, null, null, null, null);
    }

    public NewRentalDto toNewRental() {
        return new NewRentalDto(facilityId, date, companyName, companyEmail, companyCif);
    }
}
