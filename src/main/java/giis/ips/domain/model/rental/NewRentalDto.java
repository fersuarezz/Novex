package giis.ips.domain.model.rental;

import jakarta.annotation.Nullable;

import java.time.LocalDate;

/**
 * Alquiler que pide el administrador para una empresa externa: una que ya ha alquilado antes ({@code companyId}) o
 * una nueva, con sus datos.
 *
 * @param companyId empresa habitual; null si es nueva, y entonces se usan nombre, correo y CIF
 */
public record NewRentalDto(
        long facilityId,
        LocalDate date,
        @Nullable Long companyId,
        @Nullable String companyName,
        @Nullable String companyEmail,
        @Nullable String companyCif
) {
    /** Alquiler para una empresa habitual. */
    public static NewRentalDto forCompany(long facilityId, LocalDate date, long companyId) {
        return new NewRentalDto(facilityId, date, companyId, null, null, null);
    }

    /** Alquiler para una empresa nueva. */
    public static NewRentalDto forNewCompany(long facilityId, LocalDate date, String name, String email, String cif) {
        return new NewRentalDto(facilityId, date, null, name, email, cif);
    }
}
