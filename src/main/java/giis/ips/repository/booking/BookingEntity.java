package giis.ips.repository.booking;

import java.time.LocalDateTime;

public record BookingEntity(
        long id,
        LocalDateTime reserved_at,
        long pass_id,
        long facility_id
) {
}
