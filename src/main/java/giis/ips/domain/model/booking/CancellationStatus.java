package giis.ips.domain.model.booking;

import jakarta.annotation.Nullable;

import java.time.LocalDateTime;

/**
 * Cómo está el socio respecto a la penalización por cancelar.
 *
 * @param recentCancellations cancelaciones suyas que cuentan ahora para la penalización
 * @param blockedUntil        hasta cuándo no puede cancelar, o null si puede
 * @param policy              reglas de cancelación vigentes, para mostrarlas
 */
public record CancellationStatus(int recentCancellations, @Nullable LocalDateTime blockedUntil,
                                 CancellationPolicy policy) {

    public static final CancellationStatus NONE = new CancellationStatus(0, null);

    public CancellationStatus(int recentCancellations, @Nullable LocalDateTime blockedUntil) {
        this(recentCancellations, blockedUntil, CancellationPolicy.DEFAULT);
    }

    public boolean isBlocked() {
        return blockedUntil != null;
    }

    public int limit() {
        return policy.penaltyCancellations();
    }

    public long windowDays() {
        return policy.penaltyWindow().toDays();
    }

    public long noticeHours() {
        return policy.minNotice().toHours();
    }

    public long refundHours() {
        return policy.refundNotice().toHours();
    }

    public long penaltyDays() {
        return policy.penaltyDuration().toDays();
    }

    public int extraUses() {
        return policy.clubExtraUses();
    }
}
