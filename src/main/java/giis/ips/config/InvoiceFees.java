package giis.ips.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.Name;

import java.math.BigDecimal;

/**
 * Importes de la facturación.
 *
 * @param monthlyFee      cuota mensual de los eventos. TODO: temporal, hasta que cada evento tenga su precio en la
 *                        base de datos.
 * @param returnSurcharge recargo al reemitir un recibo devuelto, en tanto por uno: 0.05 es un 5 %
 */
@ConfigurationProperties(prefix = "invoice")
public record InvoiceFees(
        @Name("monthly-fee") BigDecimal monthlyFee,
        @Name("return-surcharge") BigDecimal returnSurcharge
) {
}
