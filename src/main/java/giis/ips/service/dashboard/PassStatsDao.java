package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.domain.model.dashboard.PassUsageDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Ventas de bonos: cada {@code pass} es un bono (con uno o varios usos) y cada {@code payment} una compra de uno o
 * varios bonos.
 */
public interface PassStatsDao {

    /** Compras pagadas dentro del rango que incluyen algún bono del filtro, y cuántos de esos bonos se vendieron. */
    PassSalesDto salesIn(DateRange range, DashboardFilter filter);

    /**
     * Lo recaudado por bonos cada día del rango con ventas. Con filtro de tipo, el importe de una compra con bonos de
     * varios tipos se reparte en proporción al precio base de cada bono. Sin redondear: así la suma de los días
     * coincide con el total.
     */
    Map<LocalDate, BigDecimal> revenueByDay(DateRange range, DashboardFilter filter);

    /** Bonos vendidos dentro del rango por tipo de instalación, incluidos los tipos sin ventas. Ordenado por tipo. */
    Map<String, Long> passesByFacilityType(DateRange range, DashboardFilter filter);

    /**
     * Bonos gastados en una instalación dentro del rango, con la fecha de la reserva (no la de la compra). Un uso vale
     * lo que se pagó por su bono (con descuentos, repartido por precio base como en {@link #revenueByDay}) entre
     * todos los usos que tuvo, los gastados y los que le quedan. No cuentan las reservas canceladas, que devuelven el uso.
     */
    PassUsageDto usageIn(DateRange range, long facilityId);

    /** Lo que valen los usos gastados en la instalación cada día del rango con reservas, sin redondear. */
    Map<LocalDate, BigDecimal> usageRevenueByDay(DateRange range, long facilityId);
}
