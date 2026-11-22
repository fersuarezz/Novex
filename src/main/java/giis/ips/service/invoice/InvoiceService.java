package giis.ips.service.invoice;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.UserDto;
import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;

public interface InvoiceService {

    List<ReceiptDto> listByClient(long clientId);
    List<ReceiptDto> listByMonth(YearMonth month);
    List<ReceiptDto> search(@Nullable YearMonth month, @Nullable Long clientId);
    List<ReceiptDto> listByStatus(ReceiptStatus status);
    List<ReceiptDto> listByIds(Collection<Long> receiptIds);
    List<UserDto> listClients();
    List<UserDto> listActiveClients();

    /**
     * Recibo que se generaría hoy para cada cliente activo con cuotas sin cobrar. No guarda nada.
     */
    List<NotGeneratedReceiptDto> listNotGenerated();

    /**
     * Reemisión que se generaría hoy de cada recibo {@code RECLAIMED} que todavía no la tiene: sus mismas cuotas, la
     * misma fecha de valor y un recargo. El recargo es el porcentaje configurado del importe devuelto; si el
     * reclamado ya era una reemisión, se suma a su recargo. No guarda nada.
     */
    List<NotGeneratedReceiptDto> listPendingReissues();

    /**
     * Los de {@link #listNotGenerated()} y {@link #listPendingReissues()} con emisión en el mes y del cliente
     * indicados; si falta uno de los dos, no se filtra por él. Sin ninguno de los dos no hay búsqueda y la lista está
     * vacía.
     */
    List<NotGeneratedReceiptDto> searchNotGenerated(@Nullable YearMonth month, @Nullable Long clientId);

    ReceiptDto generateReceipt(long clientId) throws ApplicationException;

    /**
     * Reclama un recibo {@code RETURNED}: pasa a {@code RECLAIMED} y su reemisión queda sin generar, como un recibo
     * más de {@link #listPendingReissues()}. No guarda la reemisión.
     *
     * @return la reemisión, sin generar
     */
    NotGeneratedReceiptDto reclaimReceipt(long receiptId) throws ApplicationException;

    /**
     * Genera la reemisión de un recibo {@code RECLAIMED} que todavía no la tiene: se guarda {@code GENERATED} y sin
     * lote, con lo calculado en {@link #listPendingReissues()}.
     *
     * @return la reemisión, generada
     */
    ReceiptDto generateReissue(long reclaimedReceiptId) throws ApplicationException;

    /**
     * Recargo al reemitir un recibo devuelto, en tanto por uno.
     */
    BigDecimal returnSurcharge();
}
