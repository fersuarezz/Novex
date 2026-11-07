package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

/**
 * Datos propios del recibo, sin su desglose.
 *
 * @param batchId      lote con el que se exportó; {@code null} mientras no se haya exportado
 * @param returnReason motivo de la devolución; solo si está {@link ReceiptStatus#RETURNED}
 */
public record Receipt(
        long id,
        long clientId,
        @Nullable Long batchId,
        ReceiptStatus status,
        @Nullable String returnReason
) {}
