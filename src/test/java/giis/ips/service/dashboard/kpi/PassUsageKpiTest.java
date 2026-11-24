package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.PassUsageDto;
import giis.ips.service.dashboard.PassStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PassUsageKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final DashboardFilter PISTA = new DashboardFilter(3L, "TENNIS", null);

    private final PassStatsDao dao = mock(PassStatsDao.class);
    private final PassUsageKpi kpi = new PassUsageKpi(dao);

    @Test
    void sustituyeALasVentasDeBonosCuandoSeFiltraPorUnaInstalacion() {
        assertEquals(KpiKey.PASS_USES, kpi.key());
        assertTrue(kpi.appliesTo(PISTA));
        assertTrue(kpi.appliesTo(new DashboardFilter(3L, "TENNIS", DashboardActivity.PASSES)));
        assertFalse(kpi.appliesTo(DashboardFilter.NONE));
        assertFalse(kpi.appliesTo(new DashboardFilter(null, "TENNIS", null)));
        assertFalse(kpi.appliesTo(new DashboardFilter(3L, "TENNIS", DashboardActivity.COURSES)));
    }

    @Test
    void muestraElImporteMedioPorUsoYLosBonosDistintosUsados() {
        when(dao.usageIn(OCTUBRE, 3)).thenReturn(new PassUsageDto(4, 2, new BigDecimal("7.0000")));

        KpiDto resultado = kpi.compute(OCTUBRE, PISTA);

        assertEquals(List.of(
                        KpiMetricDto.euros("dashboard.metric.averagePerUse", new BigDecimal("1.75")),
                        KpiMetricDto.count("dashboard.metric.passesUsed", 2)),
                resultado.metrics());
        assertNull(resultado.chart());
    }

    @Test
    void sinUsosNoHayImporteMedio() {
        when(dao.usageIn(OCTUBRE, 3)).thenReturn(new PassUsageDto(0, 0, BigDecimal.ZERO));

        KpiDto resultado = kpi.compute(OCTUBRE, PISTA);

        assertNull(resultado.metrics().get(0).value());
    }
}
