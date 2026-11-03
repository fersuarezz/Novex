package giis.ips.domain.model.dashboard;

import java.math.BigDecimal;

/**
 * Ventas de bonos en un periodo.
 *
 * @param purchases compras (pagos) que incluyen algún bono del filtro
 * @param passes    bonos vendidos
 * @param revenue   importe cobrado por esos bonos, ya con descuentos
 */
public record PassSalesDto(long purchases, long passes, BigDecimal revenue) {

    public static final PassSalesDto EMPTY = new PassSalesDto(0, 0, BigDecimal.ZERO);
}
