package giis.ips.domain.model.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDto(
        long id,
        BigDecimal amount,
        LocalDateTime createdAt
) {
}
