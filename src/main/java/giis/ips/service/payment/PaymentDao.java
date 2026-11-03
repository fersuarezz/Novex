package giis.ips.service.payment;

import java.math.BigDecimal;

public interface PaymentDao {
    long addPayment(BigDecimal amount);
}
