package giis.ips.repository.booking;

import java.time.LocalDateTime;

record BookingEntity(
        long id,
        LocalDateTime reservedAt,
        long passId,
        long facilityId
) {
}
