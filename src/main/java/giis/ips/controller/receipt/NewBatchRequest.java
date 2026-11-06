package giis.ips.controller.receipt;

import java.util.List;

public record NewBatchRequest(List<Long> receiptIds) {

    public NewBatchRequest {
        receiptIds = receiptIds == null ? List.of() : List.copyOf(receiptIds);
    }
}
