package giis.ips.domain.model.rental;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Un alquiler de una instalación a una empresa externa.
 *
 * @param usesCharge        lo que pagó la empresa por las reservas de socios canceladas, a precio de uso individual
 * @param depositDeduction  lo que se descontó de la fianza al revisarla; null si no se ha revisado
 * @param cancelTicketId    orden de mantenimiento que lo canceló, si se canceló
 */
public record RentalDto(
        long id,
        LocalDate date,
        long facilityId,
        String facilityName,
        String companyName,
        String companyEmail,
        String companyCif,
        BigDecimal price,
        BigDecimal usesCharge,
        BigDecimal deposit,
        @Nullable BigDecimal depositDeduction,
        @Nullable LocalDateTime depositResolvedAt,
        RentalStatus status,
        @Nullable LocalDateTime cancelledAt,
        @Nullable Long cancelTicketId,
        LocalDateTime createdAt
) {
    public BigDecimal total() {
        return price.add(usesCharge).add(deposit);
    }

    /**
     * Lo que se le devuelve a la empresa si el club le cancela el alquiler: todo lo que pagó, sin compensación; null
     * si no está cancelado.
     */
    @Nullable
    public BigDecimal refunded() {
        return status == RentalStatus.CANCELLED ? total() : null;
    }

    /** Lo que se le devuelve de la fianza; null si aún no se ha revisado. */
    @Nullable
    public BigDecimal depositReturned() {
        return depositDeduction == null ? null : deposit.subtract(depositDeduction);
    }

    /** El día alquilado ya ha terminado. */
    public boolean hasEnded(LocalDate today) {
        return date.isBefore(today);
    }

    public RentalState state(LocalDate today) {
        if (status == RentalStatus.CANCELLED)
            return RentalState.CANCELLED;
        return hasEnded(today) ? RentalState.FINISHED : RentalState.ACTIVE;
    }

    public DepositStatus depositStatus(LocalDate today) {
        if (status == RentalStatus.CANCELLED)
            return DepositStatus.NONE;
        if (depositDeduction != null)
            return DepositStatus.RESOLVED;
        return hasEnded(today) ? DepositStatus.PENDING : DepositStatus.WAITING;
    }

    /** Si el administrador puede revisar ya la fianza. */
    public boolean canResolveDeposit(LocalDate today) {
        return depositStatus(today) == DepositStatus.PENDING;
    }
}
