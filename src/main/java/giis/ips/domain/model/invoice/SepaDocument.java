package giis.ips.domain.model.invoice;

/**
 * Orden de domiciliación SEPA de un recibo, en PDF.
 */
public record SepaDocument(
        long receiptId,
        String fileName,
        byte[] content
) {}
