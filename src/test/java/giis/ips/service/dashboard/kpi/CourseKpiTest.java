package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.service.dashboard.CourseStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final CourseStatsDao dao = mock(CourseStatsDao.class);
    private final CourseKpi kpi = new CourseKpi(dao);

    @Test
    void sumaLaListaDeEsperaDeTodosLosCursosYMuestraLasInscripcionesActivas() {
        when(dao.invoicedRevenue(OCTUBRE, DashboardFilter.NONE)).thenReturn(new BigDecimal("85.50"));
        when(dao.newEnrolments(OCTUBRE, DashboardFilter.NONE)).thenReturn(3L);
        when(dao.enrolmentsByCourse(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new CourseEnrolmentDto(1, "Natacion", 10, 2, 1),
                new CourseEnrolmentDto(2, "Padel", 4, 1, 2)));

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertEquals(new BigDecimal("85.50"), resultado.metrics().get(0).value());
        assertEquals(BigDecimal.valueOf(3), resultado.metrics().get(1).value());
        assertEquals(BigDecimal.valueOf(3), resultado.metrics().get(2).value());
        assertEquals(List.of(
                ChartPointDto.literal("Natacion", BigDecimal.valueOf(2), "/courses"),
                ChartPointDto.literal("Padel", BigDecimal.ONE, "/courses")), resultado.chart().points());
        assertEquals("/courses", resultado.detailPath());
    }
}
