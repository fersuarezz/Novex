package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

/**
 * Datos del club como acreedor en las órdenes de domiciliación SEPA.
 */
@ConfigurationProperties(prefix = "sepa.creditor")
public record SepaCreditor(
        String identifier,
        String name,
        String address,
        @Name("postal-code") String postalCode,
        String city,
        String province,
        String country
) {
}
