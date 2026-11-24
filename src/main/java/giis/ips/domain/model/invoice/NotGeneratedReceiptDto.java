package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Recibo que se generaría hoy: con las cuotas sin cobrar de un cliente o, si reemite un recibo reclamado, con sus
 * cuotas, su fecha de valor y el recargo. Se calcula al consultarlo y no se guarda, por lo que no tiene identificador.
 *
 * @param reissueOfId recibo reclamado que reemite; {@code null} si es el de las cuotas sin cobrar
 * @param claim       número de reclamación, como en {@link ReceiptDto}; 0 si no es una reemisión
 * @param surcharge   recargo por devolución que se suma a las líneas; solo en las reemisiones
 */
public record NotGeneratedReceiptDto(
        long clientId,
        LocalDate issueDate,
        LocalDate valueDate,
        @Nullable Long reissueOfId,
        int claim,
        @Nullable BigDecimal surcharge,
        List<NewInvoiceDto> lines
) {

    public ReceiptStatus status() {
        return ReceiptStatus.NOT_GENERATED;
    }

    /**
     * Importe que se cobraría: sus cuotas y, si es una reemisión, el recargo.
     */
    public BigDecimal total() {
        BigDecimal lineTotal = lines.stream().map(NewInvoiceDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return surcharge == null ? lineTotal : lineTotal.add(surcharge);
    }
}
