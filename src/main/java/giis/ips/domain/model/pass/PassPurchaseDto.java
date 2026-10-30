package giis.ips.domain.model.pass;

import java.math.BigDecimal;
import java.util.List;

public record PassPurchaseDto(
        List<PassDetail> passes,
        BigDecimal subtotal,
        List<Discount> discounts,
        BigDecimal total
) {
    public record PassDetail(NewPassDto pass, BigDecimal price) {
    }

    public record Discount(String description, BigDecimal percent, BigDecimal amount) {
    }
}
