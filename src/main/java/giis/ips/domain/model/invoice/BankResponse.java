package giis.ips.domain.model.invoice;

import java.util.List;

/**
 * Contenido del fichero con el que el banco responde a un lote: los recibos que no pudo cobrar.
 *
 * @param batchId  lote al que responde
 * @param returned recibos devueltos, con su motivo; el resto de recibos del lote se han cobrado
 */
public record BankResponse(
        long batchId,
        List<ReturnedReceipt> returned
) {

    public BankResponse {
        returned = List.copyOf(returned);
    }
}
