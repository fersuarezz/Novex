package giis.ips.domain.model.dashboard;

import java.math.BigDecimal;

/**
 * Ventas de bonos en un periodo.
 *
 * @param purchases compras (pagos) que incluyen algún pase del filtro
 * @param passes    pases (usos) vendidos
 * @param revenue   importe cobrado por esos pases, ya con descuentos
 */
public record PassSalesDto(long purchases, long passes, BigDecimal revenue) {

    public static final PassSalesDto EMPTY = new PassSalesDto(0, 0, BigDecimal.ZERO);
}
