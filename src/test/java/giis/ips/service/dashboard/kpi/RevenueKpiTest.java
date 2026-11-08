package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.PassStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RevenueKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final DashboardFilter PISCINAS = new DashboardFilter(null, "POOL");

    private final PassStatsDao passStatsDao = mock(PassStatsDao.class);
    private final CourseStatsDao courseStatsDao = mock(CourseStatsDao.class);
    private final RevenueKpi kpi = new RevenueKpi(passStatsDao, courseStatsDao);

    @Test
    void laRecaudacionEsLaSumaDeBonosYCursosConElMismoFiltro() {
        when(passStatsDao.salesIn(OCTUBRE, PISCINAS)).thenReturn(new PassSalesDto(1, 2, new BigDecimal("60.00")));
        when(courseStatsDao.collectedRevenue(OCTUBRE, PISCINAS)).thenReturn(new BigDecimal("60.00"));

        KpiDto resultado = kpi.compute(OCTUBRE, PISCINAS);

        assertEquals(new BigDecimal("120.00"), resultado.metrics().get(0).value());
        assertEquals(KpiUnit.EUR, resultado.chart().unit());
        assertEquals(List.of(
                ChartPointDto.translated("dashboard.revenue.passes", new BigDecimal("60.00"), null),
                ChartPointDto.translated("dashboard.revenue.courses", new BigDecimal("60.00"), "/courses")),
                resultado.chart().points());
    }
}
