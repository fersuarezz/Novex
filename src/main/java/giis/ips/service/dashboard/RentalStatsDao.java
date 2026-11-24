package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Alquileres de instalaciones a empresas externas.
 */
public interface RentalStatsDao {

    /**
     * Lo que se queda el club por los alquileres cada día del rango con ingresos: el precio del alquiler y lo pagado
     * por las reservas de socios canceladas (a los socios se les devuelve el uso, no dinero) el día en que se pagó, y
     * lo descontado de la fianza el día en que se revisó. La fianza devuelta es de la empresa, así que no cuenta. Los alquileres cancelados por mantenimiento siguen contando,
     * porque no se devuelve nada. Sin redondear.
     */
    Map<LocalDate, BigDecimal> revenueByDay(DateRange range, DashboardFilter filter);
}
