package giis.ips.domain.model.facility.pool;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PoolMeasurementHistoryDto(
        long id,
        BigDecimal ph,
        BigDecimal freeChlorine,
        BigDecimal alcalinity,
        BigDecimal cyanuricAcid,
        BigDecimal calciumHardness,
        LocalDateTime measuredAt,
        String measuredBy,
        Long ticketId
) {
}
