package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Recibo con su desglose, tal como se muestra.
 *
 * @param reissueOfId recibo devuelto que reemite; {@code null} si no es una reemisión
 * @param claim       número de reclamación: 0 si no es una reemisión, 1 la primera vez que se reclaman sus cuotas
 *                    y más si reemite un recibo que ya era una reclamación
 * @param surcharge   recargo por devolución que se suma a las líneas; solo en las reemisiones
 */
public record ReceiptDto(
        long id,
        long clientId,
        LocalDate issueDate,
        LocalDate valueDate,
        @Nullable Long batchId,
        ReceiptStatus status,
        @Nullable String returnReason,
        @Nullable Long reissueOfId,
        int claim,
        @Nullable BigDecimal surcharge,
        List<InvoiceDto> lines
) {
    /**
     * Importe que se cobra: sus cuotas y, si es una reemisión, el recargo.
     */
    public BigDecimal total() {
        BigDecimal lineTotal = lines.stream().map(InvoiceDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return surcharge == null ? lineTotal : lineTotal.add(surcharge);
    }
}
