package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.service.dashboard.PassStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PassSalesKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final PassStatsDao dao = mock(PassStatsDao.class);
    private final PassSalesKpi kpi = new PassSalesKpi(dao);

    @Test
    void muestraRecaudacionBonosYCompras() {
        when(dao.salesIn(OCTUBRE, DashboardFilter.NONE)).thenReturn(new PassSalesDto(2, 7, new BigDecimal("130.00")));
        when(dao.passesByFacilityType(OCTUBRE, DashboardFilter.NONE)).thenReturn(Map.of());

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertEquals(new BigDecimal("130.00"), resultado.metrics().get(0).value());
        assertEquals(KpiUnit.EUR, resultado.metrics().get(0).unit());
        assertEquals(BigDecimal.valueOf(7), resultado.metrics().get(1).value());
        assertEquals(BigDecimal.valueOf(2), resultado.metrics().get(2).value());
    }

    @Test
    void elGraficoTieneUnaBarraPorTipoTraducibleQueLlevaASusInstalaciones() {
        Map<String, Long> porTipo = new LinkedHashMap<>();
        porTipo.put("OTHER", 5L);
        porTipo.put("POOL", 2L);
        when(dao.salesIn(OCTUBRE, DashboardFilter.NONE)).thenReturn(PassSalesDto.EMPTY);
        when(dao.passesByFacilityType(OCTUBRE, DashboardFilter.NONE)).thenReturn(porTipo);

        List<ChartPointDto> puntos = kpi.compute(OCTUBRE, DashboardFilter.NONE).chart().points();

        assertEquals(List.of(
                ChartPointDto.translated("facility.OTHER", "OTHER", BigDecimal.valueOf(5), "/facilities?type=OTHER"),
                ChartPointDto.translated("facility.POOL", "POOL", BigDecimal.valueOf(2), "/facilities?type=POOL")), puntos);
    }
}
