package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.math.BigDecimal;

/**
 * Importes del alquiler de una instalación a una empresa externa.
 *
 * @param price              precio del alquiler de un día
 * @param deposit            fianza, que se devuelve entera o en parte al revisarla
 * @param individualUsePrice precio de un uso suelto: lo que paga la empresa por cada reserva de socio que se cancela al
 *                           alquilar. Cubre el uso que se le devuelve al socio, porque un uso suelto cuesta más que
 *                           uno de bono; los usos extra de compensación
 *                           ({@code booking.cancellation.club-extra-uses}) los asume el club
 */
@ConfigurationProperties(prefix = "rental")
public record RentalFees(
        BigDecimal price,
        BigDecimal deposit,
        @Name("individual-use-price") BigDecimal individualUsePrice
) {
    public RentalFees {
        if (price == null || price.signum() < 0 || deposit == null || deposit.signum() < 0
                || individualUsePrice == null || individualUsePrice.signum() < 0) {
            throw new IllegalArgumentException("rental: price, deposit y individual-use-price deben ser importes no negativos");
        }
    }
}
