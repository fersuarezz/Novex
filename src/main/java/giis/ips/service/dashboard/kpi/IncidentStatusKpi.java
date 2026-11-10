package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartDto;
import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.service.dashboard.KpiProvider;
import giis.ips.service.dashboard.TicketStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Incidencias sin resolver ahora mismo, repartidas por su estado, se abrieran cuando se abrieran. No depende del
 * periodo. Las cerradas no se dibujan porque se acumulan sin fin y taparían al resto; las del periodo ya salen en
 * {@link IncidentResolutionTimeKpi}.
 */
@Component
@RequiredArgsConstructor
public class IncidentStatusKpi implements KpiProvider {

    /** Estados que se dibujan, en orden, con su color. */
    private static final Map<TicketStatus, ChartTone> TONES = new EnumMap<>(Map.of(
            TicketStatus.OPEN, ChartTone.DANGER,
            TicketStatus.PENDING_RESPONSE, ChartTone.WARNING,
            TicketStatus.ASSIGNED, ChartTone.PRIMARY));

    private final TicketStatsDao ticketStatsDao;

    @Override
    public KpiKey key() {
        return KpiKey.INCIDENT_STATUS;
    }

    @Override
    public KpiDto compute(DateRange range, DashboardFilter filter) {
        Map<TicketStatus, Long> countByStatus = ticketStatsDao.countByStatus(filter);
        List<ChartPointDto> points = TONES.entrySet().stream()
                .map(status -> ChartPointDto.translated("ticket.status." + status.getKey().name(),
                                BigDecimal.valueOf(countByStatus.getOrDefault(status.getKey(), 0L)),
                                // El estado es el de hoy, no el del periodo, y el listado no filtra por estado
                                Paths.TICKETS)
                        .withTone(status.getValue()))
                .toList();
        long unresolved = TONES.keySet().stream().mapToLong(status -> countByStatus.getOrDefault(status, 0L)).sum();
        return new KpiDto(key(),
                List.of(KpiMetricDto.count("dashboard.metric.unresolved", unresolved)),
                new ChartDto(ChartType.SEGMENTED, KpiUnit.COUNT, points),
                Paths.TICKETS);
    }
}
