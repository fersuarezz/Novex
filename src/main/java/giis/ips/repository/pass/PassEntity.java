package giis.ips.repository.pass;

import java.time.LocalDateTime;

record PassEntity(
        long id,
        int remainingUses,
        LocalDateTime boughtAt,
        String facilityType,
        long clientId,
        long paymentId
) {
}
