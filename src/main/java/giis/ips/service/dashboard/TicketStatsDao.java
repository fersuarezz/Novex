package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.OpenedTicketsDto;
import giis.ips.domain.model.dashboard.TicketResolutionStatsDto;
import giis.ips.domain.model.ticket.TicketStatus;

import java.util.List;
import java.util.Map;

public interface TicketStatsDao {

    /** Todas las incidencias, se abrieran cuando se abrieran, agrupadas por su estado actual. Solo aparecen los estados con alguna. */
    Map<TicketStatus, Long> countByStatus(DashboardFilter filter);

    /**
     * Incidencias abiertas dentro del rango (por {@code opened_on}) agrupadas por día y por cómo están ahora.
     * Solo aparecen los días con alguna, ordenados.
     */
    List<OpenedTicketsDto> openedByDay(DateRange range, DashboardFilter filter);

    /** Incidencias cerradas dentro del rango y su tiempo medio de resolución desde que se crearon. */
    TicketResolutionStatsDto resolutionStatsClosedIn(DateRange range, DashboardFilter filter);
}
