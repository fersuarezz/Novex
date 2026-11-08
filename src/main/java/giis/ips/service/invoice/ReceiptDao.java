package giis.ips.service.invoice;

import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptStatus;

import java.util.Collection;
import java.util.List;

public interface ReceiptDao {

    long insert(long clientId);
    List<Receipt> findByIds(Collection<Long> ids);
    List<Long> findIdsByStatus(ReceiptStatus status);
    List<Long> findIdsByBatch(long batchId);

    long insertBatch(String bankCode);
    List<ReceiptBatch> findBatches();

    /**
     * Asigna el lote a los recibos {@code GENERATED} sin lote y los deja {@code ISSUED}.
     *
     * @return cuántos recibos se han asignado
     */
    int assignBatch(Collection<Long> receiptIds, long batchId);
}
