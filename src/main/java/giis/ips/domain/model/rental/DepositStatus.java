package giis.ips.domain.model.rental;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * En qué punto está la fianza de un alquiler.
 */
public enum DepositStatus {
    /** El día aún no ha pasado: no se puede revisar. */
    WAITING,
    /** Ya ha pasado el día y el administrador no la ha revisado. */
    PENDING,
    /** El administrador ya la ha revisado */
    RESOLVED,
    /** El alquiler se canceló: no hay nada que revisar. */
    NONE;

    public static DepositStatus of(RentalStatus status, @Nullable BigDecimal deduction, LocalDate rentalDate,
                                   LocalDate today) {
        if (status == RentalStatus.CANCELLED)
            return NONE;
        if (deduction != null)
            return RESOLVED;
        return rentalDate.isBefore(today) ? PENDING : WAITING;
    }
}
