package giis.ips.domain.model.pass;

import java.time.LocalDateTime;

public record PassDto(
        long id,
        int remainingUses,
        LocalDateTime boughtAt,
        String facilityType,
        long clientId,
        long paymentId
) {
}
