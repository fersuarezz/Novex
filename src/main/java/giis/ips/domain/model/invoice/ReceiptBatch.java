package giis.ips.domain.model.invoice;

import java.time.LocalDateTime;

/**
 * Lote de recibos exportado, sin sus recibos.
 *
 * @param bankCode  entidad (dígitos 5 a 8 del IBAN) de todos los clientes del lote
 * @param createdAt cuándo se exportó
 */
public record ReceiptBatch(
        long id,
        String bankCode,
        LocalDateTime createdAt
) {}
