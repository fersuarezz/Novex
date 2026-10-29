package giis.ips.domain.model.pass;

import java.math.BigDecimal;

public record PassTypeDto(
        long id,
        int uses,
        BigDecimal basePrice
) {
}
