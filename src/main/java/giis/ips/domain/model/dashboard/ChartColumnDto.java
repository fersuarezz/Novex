package giis.ips.domain.model.dashboard;

import java.math.BigDecimal;
import java.util.List;

/**
 * Columna de una gráfica de columnas apiladas: un tramo del periodo.
 *
 * @param range  días que abarca la columna
 * @param values un valor por serie, en el mismo orden que los puntos (la leyenda) de su {@link ChartDto}
 */
public record ChartColumnDto(
        DateRange range,
        List<BigDecimal> values
) {

    public BigDecimal total() {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
