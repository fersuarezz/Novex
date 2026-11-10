package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.service.dashboard.CourseStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final CourseStatsDao dao = mock(CourseStatsDao.class);
    private final CourseKpi kpi = new CourseKpi(dao);

    @Test
    void laOcupacionSonLasPlazasOcupadasDeTodosLosCursosSobreSuAforoTotalYVaDestacada() {
        when(dao.newEnrolments(OCTUBRE, DashboardFilter.NONE)).thenReturn(3L);
        when(dao.enrolmentsByCourse(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new CourseEnrolmentDto(1, "Natacion", 10, 2, 1),
                new CourseEnrolmentDto(2, "Padel", 4, 1, 2)));

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        // 3 de 14 plazas; la lista de espera suma la de todos los cursos
        assertEquals(List.of(
                        new KpiMetricDto("dashboard.metric.occupancy", BigDecimal.valueOf(21), KpiUnit.PERCENT),
                        KpiMetricDto.count("dashboard.metric.newEnrolments", 3),
                        KpiMetricDto.count("dashboard.metric.waitlist", 3)),
                resultado.metrics());
        assertEquals("/courses", resultado.detailPath());
    }

    @Test
    void laGraficaDaLaOcupacionDeCadaCursoDeMayorAMenor() {
        when(dao.enrolmentsByCourse(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new CourseEnrolmentDto(1, "Natacion", 10, 2, 1),
                new CourseEnrolmentDto(2, "Padel", 4, 1, 2),
                new CourseEnrolmentDto(3, "Sin aforo", 0, 0, 0)));

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertEquals(KpiUnit.PERCENT, resultado.chart().unit());
        assertEquals(List.of(
                ChartPointDto.literal("Padel", BigDecimal.valueOf(25), "/courses").withWaitlist(2),
                ChartPointDto.literal("Natacion", BigDecimal.valueOf(20), "/courses").withWaitlist(1),
                ChartPointDto.literal("Sin aforo", BigDecimal.ZERO, "/courses")), resultado.chart().points());
    }

    @Test
    void entreDosCursosLlenosVaPrimeroElQueTieneGenteEsperando() {
        when(dao.enrolmentsByCourse(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new CourseEnrolmentDto(1, "Lleno", 4, 4, 0),
                new CourseEnrolmentDto(2, "Lleno con cola", 2, 2, 3)));

        List<ChartPointDto> puntos = kpi.compute(OCTUBRE, DashboardFilter.NONE).chart().points();

        assertEquals(List.of(
                ChartPointDto.literal("Lleno con cola", BigDecimal.valueOf(100), "/courses").withWaitlist(3),
                ChartPointDto.literal("Lleno", BigDecimal.valueOf(100), "/courses")), puntos);
    }

    @Test
    void sinCursosEnElPeriodoNoHayOcupacion() {
        when(dao.enrolmentsByCourse(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of());

        assertNull(kpi.compute(OCTUBRE, DashboardFilter.NONE).metrics().get(0).value());
    }

    @Test
    void esDeCursillos() {
        assertEquals(DashboardActivity.COURSES, kpi.activity());
    }
}
