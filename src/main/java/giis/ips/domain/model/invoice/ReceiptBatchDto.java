package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lote con sus recibos, tal como se muestra.
 *
 * @param intake respuesta del banco; {@code null} mientras no haya respondido
 */
public record ReceiptBatchDto(
        ReceiptBatch batch,
        List<ReceiptDto> receipts,
        @Nullable Intake intake
) {

    public BigDecimal total() {
        return receipts.stream().map(ReceiptDto::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
