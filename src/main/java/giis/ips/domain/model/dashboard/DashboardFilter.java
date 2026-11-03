package giis.ips.domain.model.dashboard;

import jakarta.annotation.Nullable;

/**
 * Filtros del dashboard. Un valor nulo significa «todas». Para añadir un filtro nuevo basta con un campo
 * más aquí: llega a todos los {@code KpiProvider} y cada uno decide si le aplica.
 *
 * @param facilityId   instalación concreta
 * @param facilityType tipo de instalación; también es el tipo de bono, porque cada bono vale para un tipo
 */
public record DashboardFilter(
        @Nullable Long facilityId,
        @Nullable String facilityType
) {
    /** Sin filtros: todo el club. */
    public static final DashboardFilter NONE = new DashboardFilter(null, null);

    public DashboardFilter {
        // Los <select> envían "" para «todas»
        if (facilityType != null && facilityType.isBlank()) {
            facilityType = null;
        }
    }

    public boolean isEmpty() {
        return facilityId == null && facilityType == null;
    }
}
