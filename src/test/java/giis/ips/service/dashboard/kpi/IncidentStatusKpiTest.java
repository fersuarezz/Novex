package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.service.dashboard.TicketStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IncidentStatusKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final DashboardFilter PISCINA = new DashboardFilter(1L, "POOL", null);

    private final TicketStatsDao dao = mock(TicketStatsDao.class);
    private final IncidentStatusKpi kpi = new IncidentStatusKpi(dao);

    @Test
    void hayUnPuntoPorEstadoSinResolverAunqueNoTengaIncidencias() {
        when(dao.countByStatus(PISCINA)).thenReturn(Map.of(TicketStatus.OPEN, 2L, TicketStatus.CLOSED, 3L));

        KpiDto resultado = kpi.compute(OCTUBRE, PISCINA);

        assertEquals(KpiKey.INCIDENT_STATUS, resultado.key());
        assertEquals(ChartType.SEGMENTED, resultado.chart().type());
        assertEquals(List.of("ticket.status.OPEN", "ticket.status.PENDING_RESPONSE", "ticket.status.ASSIGNED"),
                resultado.chart().points().stream().map(ChartPointDto::labelKey).toList());
        assertEquals(List.of(BigDecimal.valueOf(2), BigDecimal.ZERO, BigDecimal.ZERO),
                resultado.chart().points().stream().map(ChartPointDto::value).toList());
    }

    @Test
    void cadaEstadoLlevaAlListadoFiltradoPorEseEstadoYTieneSuColor() {
        when(dao.countByStatus(PISCINA)).thenReturn(Map.of());

        List<ChartPointDto> puntos = kpi.compute(OCTUBRE, PISCINA).chart().points();

        assertEquals("/tickets?status=OPEN", puntos.get(0).href());
        assertEquals(ChartTone.DANGER, puntos.get(0).tone());
        assertEquals(ChartTone.WARNING, puntos.get(1).tone());
        assertEquals(ChartTone.PRIMARY, puntos.get(2).tone());
    }

    @Test
    void laCifraDestacadaSonLasSinResolverYElDetalleEsElListadoDeIncidencias() {
        when(dao.countByStatus(PISCINA)).thenReturn(Map.of(
                TicketStatus.OPEN, 2L, TicketStatus.ASSIGNED, 1L, TicketStatus.CLOSED, 40L));

        KpiDto resultado = kpi.compute(OCTUBRE, PISCINA);

        assertEquals("dashboard.metric.unresolved", resultado.metrics().get(0).labelKey());
        assertEquals(BigDecimal.valueOf(3), resultado.metrics().get(0).value());
        assertEquals("/tickets", resultado.detailPath());
    }
}
