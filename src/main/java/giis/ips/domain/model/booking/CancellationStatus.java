package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * Cómo está el socio respecto a la penalización por cancelar.
 *
 * @param recentCancellations cancelaciones suyas que cuentan ahora para la penalización
 * @param blockedUntil        hasta cuándo no puede cancelar, o null si puede
 */
public record CancellationStatus(int recentCancellations, @Nullable LocalDateTime blockedUntil) {

    public static final CancellationStatus NONE = new CancellationStatus(0, null);

    public boolean isBlocked() {
        return blockedUntil != null;
    }

    public int limit() {
        return CancellationPolicy.PENALTY_CANCELLATIONS;
    }

    public long windowDays() {
        return CancellationPolicy.PENALTY_WINDOW.toDays();
    }

    public long noticeHours() {
        return CancellationPolicy.MIN_NOTICE.toHours();
    }

    public long refundHours() {
        return CancellationPolicy.REFUND_NOTICE.toHours();
    }

    public long penaltyDays() {
        return CancellationPolicy.PENALTY_DURATION.toDays();
    }
}
