package giis.ips.domain.model.booking;

import java.time.LocalDateTime;

public record BookingDto(
        long id,
        LocalDateTime reservedAt,
        long passId,
        long facilityId
) {
}
