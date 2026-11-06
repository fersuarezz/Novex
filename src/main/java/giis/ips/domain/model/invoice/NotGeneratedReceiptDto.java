package giis.ips.domain.model.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Recibo que se generaría hoy con las cuotas sin cobrar de un cliente. Se calcula al consultarlo y no se guarda, por
 * lo que no tiene identificador.
 */
public record NotGeneratedReceiptDto(
        long clientId,
        LocalDate issueDate,
        LocalDate valueDate,
        List<NewInvoiceDto> lines
) {

    public ReceiptStatus status() {
        return ReceiptStatus.NOT_GENERATED;
    }

    public BigDecimal total() {
        return lines.stream().map(NewInvoiceDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
