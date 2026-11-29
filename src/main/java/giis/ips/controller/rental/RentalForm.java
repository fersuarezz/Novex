package giis.ips.controller.rental;

import giis.ips.domain.model.rental.NewRentalDto;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Datos del formulario de alquiler. Los campos son nulos mientras no se rellenan, para poder volver a mostrar el
 * formulario a medias.
 *
 * @param companyId empresa habitual elegida; null para una nueva, con nombre, correo y CIF
 */
public record RentalForm(
        @NotNull Long facilityId,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        Long companyId,
        String companyName,
        String companyEmail,
        String companyCif
) {
    public static RentalForm empty() {
        return new RentalForm(null, null, null, null, null, null);
    }

    /** Si se da de alta una empresa nueva en vez de elegir una habitual. */
    public boolean isNewCompany() {
        return companyId == null;
    }

    public NewRentalDto toNewRental() {
        return isNewCompany()
                ? NewRentalDto.forNewCompany(facilityId, date, companyName, companyEmail, companyCif)
                : NewRentalDto.forCompany(facilityId, date, companyId);
    }
}
