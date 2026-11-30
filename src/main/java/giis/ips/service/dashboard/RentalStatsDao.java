package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.RentalDepositDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Alquileres de instalaciones a empresas externas.
 */
public interface RentalStatsDao {

    Map<LocalDate, BigDecimal> incomeByDay(DateRange range, DashboardFilter filter, LocalDate today);

    Map<LocalDate, BigDecimal> depositDeductionsByDay(DateRange range, DashboardFilter filter);

    List<RentalDepositDto> depositsIn(DateRange range, DashboardFilter filter);
}
