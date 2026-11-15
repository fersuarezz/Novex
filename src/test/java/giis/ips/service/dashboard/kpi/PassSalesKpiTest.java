package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.service.dashboard.PassStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PassSalesKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final PassStatsDao dao = mock(PassStatsDao.class);
    private final PassSalesKpi kpi = new PassSalesKpi(dao);

    @Test
    void muestraLosBonosVendidosYLasComprasSinImportes() {
        when(dao.salesIn(OCTUBRE, DashboardFilter.NONE)).thenReturn(new PassSalesDto(2, 7));
        when(dao.passesByFacilityType(OCTUBRE, DashboardFilter.NONE)).thenReturn(Map.of());

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertEquals(List.of(
                        KpiMetricDto.count("dashboard.metric.passesSold", 7),
                        KpiMetricDto.count("dashboard.metric.purchases", 2)),
                resultado.metrics());
    }

    @Test
    void elGraficoTieneUnaBarraPorTipoDeMayorAMenorQueLlevaASusInstalaciones() {
        Map<String, Long> porTipo = new LinkedHashMap<>();
        porTipo.put("GYM", 0L);
        porTipo.put("OTHER", 2L);
        porTipo.put("POOL", 5L);
        when(dao.salesIn(OCTUBRE, DashboardFilter.NONE)).thenReturn(PassSalesDto.EMPTY);
        when(dao.passesByFacilityType(OCTUBRE, DashboardFilter.NONE)).thenReturn(porTipo);

        List<ChartPointDto> puntos = kpi.compute(OCTUBRE, DashboardFilter.NONE).chart().points();

        assertEquals(List.of(
                ChartPointDto.translated("facility.POOL", "POOL", BigDecimal.valueOf(5), "/facilities?type=POOL"),
                ChartPointDto.translated("facility.OTHER", "OTHER", BigDecimal.valueOf(2), "/facilities?type=OTHER"),
                ChartPointDto.translated("facility.GYM", "GYM", BigDecimal.ZERO, "/facilities?type=GYM")), puntos);
    }

    @Test
    void esDeBonos() {
        assertEquals(DashboardActivity.PASSES, kpi.activity());
    }

    @Test
    void soloSaleCuandoNoSeFiltraPorUnaInstalacionConcretaNiPorCursillos() {
        assertTrue(kpi.appliesTo(DashboardFilter.NONE));
        assertTrue(kpi.appliesTo(new DashboardFilter(null, "POOL", DashboardActivity.PASSES)));
        assertFalse(kpi.appliesTo(new DashboardFilter(1L, "POOL", null)));
        assertFalse(kpi.appliesTo(new DashboardFilter(null, null, DashboardActivity.COURSES)));
    }
}
