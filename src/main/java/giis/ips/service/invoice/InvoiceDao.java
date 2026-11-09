package giis.ips.service.invoice;

import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;

import java.time.YearMonth;
import java.util.Collection;
import java.util.List;

public interface InvoiceDao {

    long insert(long receiptId, NewInvoiceDto invoice);
    List<InvoiceDto> findByClient(long clientId);
    List<InvoiceDto> findByIssueMonth(YearMonth month);
    List<InvoiceDto> findByReceipts(Collection<Long> receiptIds);

    /**
     * Marca las facturas de los recibos como rechazadas en la respuesta del banco.
     *
     * @return cuántas facturas se han marcado
     */
    int markRejected(Collection<Long> receiptIds, long intakeId);
}
