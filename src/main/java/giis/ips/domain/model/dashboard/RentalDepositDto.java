package giis.ips.domain.model.dashboard;

import giis.ips.domain.model.rental.DepositStatus;
import giis.ips.domain.model.rental.RentalStatus;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RentalDepositDto(
        LocalDate rentalDate,
        RentalStatus status,
        BigDecimal deposit,
        @Nullable BigDecimal deduction
) {
    public DepositStatus depositStatus(LocalDate today) {
        return DepositStatus.of(status, deduction, rentalDate, today);
    }
}
