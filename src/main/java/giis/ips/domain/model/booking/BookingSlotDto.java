package giis.ips.domain.model.booking;

import java.time.LocalDateTime;

public record BookingSlotDto(long facilityId, long clientId, LocalDateTime reservedAt, int hours) {

    public LocalDateTime end() {
        return reservedAt.plusHours(hours);
    }
}
