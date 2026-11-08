package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.TicketResolutionStatsDto;
import giis.ips.service.dashboard.TicketStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IncidentResolutionTimeKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final TicketStatsDao dao = mock(TicketStatsDao.class);
    private final IncidentResolutionTimeKpi kpi = new IncidentResolutionTimeKpi(dao);

    @Test
    void muestraElTiempoMedioEnMinutosEnterosYLasAbiertasYCerradasEnElPeriodo() {
        when(dao.resolutionStatsClosedIn(OCTUBRE, DashboardFilter.NONE))
                .thenReturn(new TicketResolutionStatsDto(3, Duration.ofMinutes(95).plusSeconds(30)));
        when(dao.countOpenedIn(OCTUBRE, DashboardFilter.NONE)).thenReturn(5L);

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertEquals(BigDecimal.valueOf(96), resultado.metrics().get(0).value());
        assertEquals(KpiUnit.DURATION, resultado.metrics().get(0).unit());
        assertEquals(BigDecimal.valueOf(5), resultado.metrics().get(1).value());
        assertEquals(BigDecimal.valueOf(3), resultado.metrics().get(2).value());
    }

    @Test
    void sinIncidenciasCerradasNoHayTiempoMedio() {
        when(dao.resolutionStatsClosedIn(OCTUBRE, DashboardFilter.NONE)).thenReturn(new TicketResolutionStatsDto(0, null));

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertNull(resultado.metrics().get(0).value());
        assertEquals(BigDecimal.ZERO, resultado.metrics().get(2).value());
        assertNull(resultado.chart());
    }
}
