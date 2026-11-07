package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.math.BigDecimal;

/**
 * Cuota mensual de los eventos. TODO: temporal, hasta que cada evento tenga su precio en la base de datos.
 */
@ConfigurationProperties(prefix = "invoice")
public record InvoiceFees(
        @Name("monthly-fee") BigDecimal monthlyFee
) {
}
