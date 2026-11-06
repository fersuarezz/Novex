package giis.ips.domain.model.invoice;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lote con sus recibos, tal como se muestra.
 */
public record ReceiptBatchDto(
        ReceiptBatch batch,
        List<ReceiptDto> receipts
) {

    public BigDecimal total() {
        return receipts.stream().map(ReceiptDto::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
