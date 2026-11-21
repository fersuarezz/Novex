package giis.ips.controller.receipt;

import java.util.List;

/**
 * @param receiptIds       recibos generados que van en el lote
 * @param includeReclaimed si se genera y se incluye también la reemisión de cada recibo reclamado
 */
public record NewBatchRequest(List<Long> receiptIds, Boolean includeReclaimed) {

    public NewBatchRequest {
        receiptIds = receiptIds == null ? List.of() : List.copyOf(receiptIds);
        includeReclaimed = Boolean.TRUE.equals(includeReclaimed);
    }
}
