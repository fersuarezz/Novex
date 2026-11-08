package giis.ips.domain.model.invoice;

import java.util.List;

/**
 * Resultado de emitir un lote: su número, con el que se identifica ante el banco, y un documento SEPA
 * por cada recibo.
 */
public record ReceiptBatchExport(
        long batchId,
        List<SepaDocument> documents
) {}
