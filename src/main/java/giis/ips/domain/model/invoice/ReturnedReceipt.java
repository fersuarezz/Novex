package giis.ips.domain.model.invoice;

/**
 * Recibo que el banco no pudo cobrar, tal como aparece en su respuesta.
 */
public record ReturnedReceipt(
        long receiptId,
        String reason
) {}
