package giis.ips.domain.model.pass;

import java.math.BigDecimal;

public record PassTypeDto(
        int uses,
        BigDecimal basePrice
) {
}
