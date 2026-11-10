package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.OpenedTicketsDto;
import giis.ips.domain.model.dashboard.TicketResolutionStatsDto;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.TicketStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

/**
 * Incidencias del periodo: el tiempo medio que tardaron en resolverse las cerradas en él y cuántas se abrieron.
 * La gráfica muestra cuándo se abrieron, en ambos estados como pidió el PO: las que siguen sin resolver y las que
 * ya están resueltas.
 */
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
        List<OpenedTicketsDto> opened = ticketStatsDao.openedByDay(range, filter);
        // El listado no filtra por estado ni por instalación: lleva a las abiertas en los mismos días
        String openedInRange = Paths.ticketsOpenedIn(range);
        ChartDto chart = TimeSeriesChart.stacked(KpiUnit.COUNT, range, List.of(
                new TimeSeriesChart.Series("dashboard.incidents.unresolved", openedInRange, ChartTone.WARNING,
                        byDay(opened, OpenedTicketsDto::unresolved)),
                new TimeSeriesChart.Series("dashboard.incidents.resolved", openedInRange, ChartTone.NEUTRAL,
                        byDay(opened, OpenedTicketsDto::closed))));
        return new KpiDto(key(),
                List.of(KpiMetricDto.duration("dashboard.metric.averageResolution", stats.averageResolution()),
                        KpiMetricDto.count("dashboard.metric.opened", chart.total().longValueExact()),
                        KpiMetricDto.count("dashboard.metric.closed", stats.closedCount())),
                chart,
                openedInRange);
    }

    private static Map<LocalDate, BigDecimal> byDay(List<OpenedTicketsDto> opened, ToLongFunction<OpenedTicketsDto> count) {
        return opened.stream().collect(Collectors.toMap(OpenedTicketsDto::day, day -> BigDecimal.valueOf(count.applyAsLong(day))));
    }
}
