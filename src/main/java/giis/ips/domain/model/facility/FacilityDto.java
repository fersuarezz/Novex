package giis.ips.domain.model.facility;

import jakarta.annotation.Nullable;

/**
 * @param capacity    aforo: el máximo de personas, también de una reserva en grupo
 * @param minCapacity aforo mínimo: socios que necesita como poco una reserva en grupo (por ejemplo, 14 en un campo de
 *                    fútbol 7), o null para {@link #DEFAULT_MIN_CAPACITY}. Solo en las de uso colectivo
 */
public record FacilityDto(
        long id,
        String name,
        FacilityTypeDto type,
        int capacity,
        Long teamId,
        @Nullable Integer minCapacity
) {
    /** Un grupo lo forman al menos el socio que reserva y otro más. */
    public static final int DEFAULT_MIN_CAPACITY = 2;

    public FacilityDto(long id, String name, FacilityTypeDto type, int capacity, Long teamId) {
        this(id, name, type, capacity, teamId, null);
    }

    public boolean isPool() {
        return type.isPool();
    }

    /**
     * Socios que necesita como poco una reserva en grupo, contando al que reserva.
     */
    public int effectiveMinCapacity() {
        return minCapacity == null ? DEFAULT_MIN_CAPACITY : minCapacity;
    }
}
