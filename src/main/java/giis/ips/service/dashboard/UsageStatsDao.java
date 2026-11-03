package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;

import java.util.List;

public interface UsageStatsDao {

    /** Reservas hechas dentro del rango por instalación, incluidas las que no tienen ninguna. Ordenado por nombre. */
    List<FacilityUsageDto> bookingsByFacility(DateRange range, DashboardFilter filter);

    /** Socios del club: clientes con la cuenta activa. */
    long countActiveMembers();
}
