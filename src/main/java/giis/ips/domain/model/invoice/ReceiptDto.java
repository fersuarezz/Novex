package giis.ips.domain.model.invoice;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReceiptDto(
        long id,
        long clientId,
        LocalDate issueDate,
        LocalDate valueDate,
        @Nullable Long batchId,
        ReceiptStatus status,
        @Nullable String returnReason,
        List<InvoiceDto> lines
) {

    public BigDecimal total() {
        return lines.stream().map(InvoiceDto::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
