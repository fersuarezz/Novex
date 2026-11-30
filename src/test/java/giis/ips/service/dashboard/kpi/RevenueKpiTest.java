package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.TimeBucket;
import giis.ips.service.dashboard.CourseStatsDao;
import giis.ips.service.dashboard.PassStatsDao;
import giis.ips.service.dashboard.RentalStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RevenueKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final DashboardFilter PISCINAS = new DashboardFilter(null, "POOL", null);
    private static final LocalDate HOY = LocalDate.of(2026, 11, 30);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    private final PassStatsDao passStatsDao = mock(PassStatsDao.class);
    private final CourseStatsDao courseStatsDao = mock(CourseStatsDao.class);
    private final RentalStatsDao rentalStatsDao = mock(RentalStatsDao.class);
    private final RevenueKpi kpi = new RevenueKpi(passStatsDao, courseStatsDao, rentalStatsDao, RELOJ);

    @Test
    void laRecaudacionEsLaSumaDeBonosCursosYAlquileresConElMismoFiltroYSuEvolucionPorDia() {
        when(passStatsDao.revenueByDay(OCTUBRE, PISCINAS)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 3), new BigDecimal("8.0000"),
                LocalDate.of(2026, 10, 31), new BigDecimal("52.0000")));
        when(courseStatsDao.collectedRevenueByDay(OCTUBRE, PISCINAS)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 1), new BigDecimal("60.00")));
        when(rentalStatsDao.incomeByDay(OCTUBRE, PISCINAS, HOY)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 10), new BigDecimal("450.00")));
        when(rentalStatsDao.depositDeductionsByDay(OCTUBRE, PISCINAS)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 10), new BigDecimal("30.00")));

        KpiDto resultado = kpi.compute(OCTUBRE, PISCINAS);

        assertEquals(List.of(
                        KpiMetricDto.euros("dashboard.metric.totalRevenue", new BigDecimal("600.00")),
                        KpiMetricDto.euros("dashboard.revenue.passes", new BigDecimal("60.00")),
                        KpiMetricDto.euros("dashboard.revenue.courses", new BigDecimal("60.00")),
                        KpiMetricDto.euros("dashboard.revenue.rentals", new BigDecimal("480.00"))),
                resultado.metrics());
        assertEquals(ChartType.COLUMNS, resultado.chart().type());
        assertEquals(KpiUnit.EUR, resultado.chart().unit());
        assertEquals(TimeBucket.DAY, resultado.chart().bucket());
        assertEquals(List.of(
                ChartPointDto.translated("dashboard.revenue.passes", new BigDecimal("60.0000"), null).withTone(ChartTone.PASSES),
                ChartPointDto.translated("dashboard.revenue.courses", new BigDecimal("60.00"), "/courses").withTone(ChartTone.COURSES),
                ChartPointDto.translated("dashboard.revenue.rentals", new BigDecimal("480.00"), null).withTone(ChartTone.RENTALS)),
                resultado.chart().points());
        assertEquals(31, resultado.chart().columns().size());
        assertEquals(List.of(BigDecimal.ZERO, new BigDecimal("60.00"), BigDecimal.ZERO), resultado.chart().columns().get(0).values());
        assertEquals(List.of(new BigDecimal("8.0000"), BigDecimal.ZERO, BigDecimal.ZERO), resultado.chart().columns().get(2).values());
        assertEquals(List.of(BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("480.00")), resultado.chart().columns().get(9).values());
    }

    @Test
    void alFiltrarPorUnaActividadSoloSeSumaEsaYNoSeDesglosa() {
        DashboardFilter cursillos = new DashboardFilter(null, null, DashboardActivity.COURSES);
        when(courseStatsDao.collectedRevenueByDay(OCTUBRE, cursillos)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 1), new BigDecimal("60.00")));

        KpiDto resultado = kpi.compute(OCTUBRE, cursillos);

        assertEquals(List.of(KpiMetricDto.euros("dashboard.metric.totalRevenue", new BigDecimal("60.00"))),
                resultado.metrics());
        assertEquals(List.of(ChartPointDto.translated("dashboard.revenue.courses", new BigDecimal("60.00"), "/courses")
                .withTone(ChartTone.COURSES)), resultado.chart().points());
        assertEquals(List.of(new BigDecimal("60.00")), resultado.chart().columns().get(0).values());
        // Los alquileres no son una actividad del filtro: solo se suman sin filtrar por actividad
        verifyNoInteractions(passStatsDao, rentalStatsDao);
    }

    @Test
    void conSoloBonosNoSeConsultanLosCursos() {
        DashboardFilter bonos = new DashboardFilter(null, null, DashboardActivity.PASSES);
        when(passStatsDao.revenueByDay(OCTUBRE, bonos)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 3), new BigDecimal("22.40")));

        KpiDto resultado = kpi.compute(OCTUBRE, bonos);

        assertEquals(List.of(KpiMetricDto.euros("dashboard.metric.totalRevenue", new BigDecimal("22.40"))),
                resultado.metrics());
        assertEquals(ChartTone.PASSES, resultado.chart().points().get(0).tone());
        verifyNoInteractions(courseStatsDao, rentalStatsDao);
    }

    @Test
    void enUnaInstalacionLosBonosCuentanPorUsoYNoPorVenta() {
        DashboardFilter pista = new DashboardFilter(3L, "TENNIS", null);
        when(passStatsDao.usageRevenueByDay(OCTUBRE, 3)).thenReturn(Map.of(
                LocalDate.of(2026, 10, 5), new BigDecimal("1.60")));
        when(courseStatsDao.collectedRevenueByDay(OCTUBRE, pista)).thenReturn(Map.of());

        KpiDto resultado = kpi.compute(OCTUBRE, pista);

        assertEquals(List.of(
                        KpiMetricDto.euros("dashboard.metric.totalRevenue", new BigDecimal("1.60")),
                        KpiMetricDto.euros("dashboard.revenue.passesByUse", new BigDecimal("1.60")),
                        KpiMetricDto.euros("dashboard.revenue.courses", new BigDecimal("0.00")),
                        KpiMetricDto.euros("dashboard.revenue.rentals", new BigDecimal("0.00"))),
                resultado.metrics());
        verify(rentalStatsDao).incomeByDay(OCTUBRE, pista, HOY);
        verify(rentalStatsDao).depositDeductionsByDay(OCTUBRE, pista);
        verify(passStatsDao, never()).revenueByDay(any(), any());
    }
}
