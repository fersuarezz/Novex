package giis.ips.repository.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

record PaymentEntity(
        long id,
        BigDecimal amount,
        LocalDateTime createdAt
) {
}
