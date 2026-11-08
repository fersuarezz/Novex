package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.TicketResolutionStatsDto;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.TicketStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Tiempo medio que tardaron en resolverse las incidencias cerradas durante el periodo. */
@Component
@RequiredArgsConstructor
public class IncidentResolutionTimeKpi implements KpiProvider {

    private final TicketStatsDao ticketStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.INCIDENT_RESOLUTION_TIME;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        TicketResolutionStatsDto stats = ticketStatsDao.resolutionStatsClosedIn(range, filter);
        return new KpiDto(key(),
                List.of(KpiMetricDto.duration("dashboard.metric.averageResolution", stats.averageResolution()),
                        KpiMetricDto.count("dashboard.metric.opened", ticketStatsDao.countOpenedIn(range, filter)),
                        KpiMetricDto.count("dashboard.metric.closed", stats.closedCount())),
                null,
                Paths.TICKETS);
    }
}
