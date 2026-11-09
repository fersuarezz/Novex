package giis.ips.domain.model.invoice;

/**
 * Resultado de registrar la respuesta del banco a un lote.
 *
 * @param collected cuántos recibos se han cobrado
 * @param returned  cuántos recibos se han devuelto
 */
public record BankResponseResult(
        long batchId,
        int collected,
        int returned
) {}
