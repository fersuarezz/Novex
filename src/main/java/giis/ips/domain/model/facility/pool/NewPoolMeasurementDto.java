package giis.ips.domain.model.facility.pool;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record NewPoolMeasurementDto(

        @NotNull
        BigDecimal ph,

        @NotNull
        BigDecimal freeChlorine,

        @NotNull
        BigDecimal alcalinity,

        @NotNull
        BigDecimal cyanuricAcid,

        @NotNull
        BigDecimal calciumHardness
) {
}
