package giis.ips.service.invoice;

import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;

public interface InvoiceDao {

    long insert(long receiptId, NewInvoiceDto invoice);
    List<InvoiceDto> findByClient(long clientId);
    List<InvoiceDto> findByIssueMonth(YearMonth month);
    List<InvoiceDto> findByReceipts(Collection<Long> receiptIds);

    /**
     * Copia las facturas de un recibo en otro para volver a cobrarlas: con la fecha de emisión indicada, la misma
     * fecha de valor y como un cobro más de cada cuota.
     *
     * @return cuántas facturas se han copiado
     */
    int copyToReceipt(long fromReceiptId, long toReceiptId, LocalDate issueDate);

    /**
     * Marca las facturas de los recibos como rechazadas en la respuesta del banco.
     *
     * @return cuántas facturas se han marcado
     */
    int markRejected(Collection<Long> receiptIds, long intakeId);
}
