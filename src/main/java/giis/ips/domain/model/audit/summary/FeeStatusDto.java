package giis.ips.domain.model.audit.summary;

import giis.ips.domain.model.invoice.ReceiptStatus;

import java.math.BigDecimal;

/**
 * Cuotas de cursos cuyo recibo está en un estado.
 *
 * @param receipts recibos distintos
 * @param amount   suma de sus cuotas
 */
public record FeeStatusDto(ReceiptStatus status, long receipts, BigDecimal amount) {

    /** Solo lo cobrado es ingreso. */
    public boolean isIncome() {
        return status == ReceiptStatus.COLLECTED;
    }
}
