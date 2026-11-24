package giis.ips.domain.model.rental;

import java.time.LocalDate;

/**
 * Alquiler que pide el administrador para una empresa externa.
 */
public record NewRentalDto(
        long facilityId,
        LocalDate date,
        String companyName,
        String companyEmail,
        String companyCif
) {
}
