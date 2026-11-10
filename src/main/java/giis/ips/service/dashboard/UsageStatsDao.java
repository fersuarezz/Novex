package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;

import java.util.List;

public interface UsageStatsDao {

    /**
     * Usos (reservas no canceladas, una por socio) que empiezan dentro del rango, por instalación reservable,
     * incluidas las que no tienen ninguno. Las de tipo {@code NONE} no aparecen. Ordenado por nombre.
     */
    List<FacilityUsageDto> bookingsByFacility(DateRange range, DashboardFilter filter);

    /** Socios del club: clientes con la cuenta activa. */
    long countActiveMembers();
}
