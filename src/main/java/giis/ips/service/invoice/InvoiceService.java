package giis.ips.service.invoice;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.UserDto;
import jakarta.annotation.Nullable;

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
     * Los de {@link #listNotGenerated()} con emisión en el mes y del cliente indicados; si falta uno de los dos, no
     * se filtra por él. Sin ninguno de los dos no hay búsqueda y la lista está vacía.
     */
    List<NotGeneratedReceiptDto> searchNotGenerated(@Nullable YearMonth month, @Nullable Long clientId);

    ReceiptDto generateReceipt(long clientId) throws ApplicationException;
}
