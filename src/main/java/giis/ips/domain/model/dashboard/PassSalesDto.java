package giis.ips.domain.model.dashboard;

/**
 * Ventas de bonos en un periodo. Lo recaudado se calcula aparte, por día.
 *
 * @param purchases compras (pagos) que incluyen algún bono del filtro
 * @param passes    bonos vendidos
 */
public record PassSalesDto(long purchases, long passes) {

    public static final PassSalesDto EMPTY = new PassSalesDto(0, 0);
}
