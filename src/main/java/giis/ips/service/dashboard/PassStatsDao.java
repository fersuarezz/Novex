package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;

import java.util.Map;

/**
 * Ventas de bonos: cada {@code pass} es un bono (con uno o varios usos) y cada {@code payment} una compra de uno o
 * varios bonos.
 */
public interface PassStatsDao {

    /**
     * Compras pagadas dentro del rango. Con filtro de tipo, el importe de una compra con bonos de varios tipos
     * se reparte en proporción al precio base de cada bono.
     */
    PassSalesDto salesIn(DateRange range, DashboardFilter filter);

    /** Bonos vendidos dentro del rango por tipo de instalación, incluidos los tipos sin ventas. Ordenado por tipo. */
    Map<String, Long> passesByFacilityType(DateRange range, DashboardFilter filter);
}
