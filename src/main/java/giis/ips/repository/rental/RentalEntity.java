package giis.ips.repository.rental;

import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Fila de {@code facility_rental} con el nombre de la instalación y los datos de la empresa.
 */
record RentalEntity(
        long id,
        LocalDate rentalDate,
        long facilityId,
        String facilityName,
        String companyName,
        String companyEmail,
        String companyCif,
        BigDecimal price,
        BigDecimal usesCharge,
        BigDecimal deposit,
        BigDecimal depositDeduction,
        LocalDateTime depositResolvedAt,
        String status,
        LocalDateTime cancelledAt,
        Long cancelTicketId,
        LocalDateTime createdAt
) {
    RentalDto toDto() {
        return new RentalDto(id, rentalDate, facilityId, facilityName, companyName, companyEmail, companyCif, price,
                usesCharge, deposit, depositDeduction, depositResolvedAt, RentalStatus.valueOf(status), cancelledAt,
                cancelTicketId, createdAt);
    }
}
