package giis.ips.domain.model.facility.pool;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PoolMeasurementDto (
        Long id,
        BigDecimal ph,
        BigDecimal freeChlorine,
        BigDecimal alcalinity,
        BigDecimal cyanuricAcid,
        BigDecimal calciumHardness,
        LocalDateTime measuredAt,
        Long facilityId,
        Long userId
) {
}
