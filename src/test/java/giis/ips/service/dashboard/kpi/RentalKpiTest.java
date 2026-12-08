package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.ChartTone;
import giis.ips.domain.model.dashboard.ChartType;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.dashboard.KpiMetricDto;
import giis.ips.domain.model.dashboard.KpiUnit;
import giis.ips.domain.model.dashboard.RentalDepositDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.service.dashboard.RentalStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RentalKpiTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 23);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    private static final DateRange NOVIEMBRE = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final BigDecimal FIANZA = new BigDecimal("500.00");

    private final RentalStatsDao dao = mock(RentalStatsDao.class);
    private final RentalKpi kpi = new RentalKpi(dao, RELOJ);

    @Test
    void reparteLasFianzasSinLasDeAlquileresCanceladosYCadaTramoTieneSuColor() {
        stubAlquileres();

        KpiDto resultado = kpi.compute(NOVIEMBRE, DashboardFilter.NONE);

        assertEquals(KpiKey.RENTALS, resultado.key());
        assertEquals(ChartType.SEGMENTED, resultado.chart().type());
        assertEquals(KpiUnit.EUR, resultado.chart().unit());
        List<ChartPointDto> puntos = resultado.chart().points();
        assertEquals(List.of("dashboard.deposit.waiting", "rental.deposit.PENDING", "dashboard.deposit.returned",
                        "dashboard.deposit.deducted"),
                puntos.stream().map(ChartPointDto::labelKey).toList());
        assertEquals(List.of(FIANZA, FIANZA, new BigDecimal("379.50"), new BigDecimal("120.50")),
                puntos.stream().map(ChartPointDto::value).toList());
        assertEquals(List.of(ChartTone.PRIMARY, ChartTone.WARNING, ChartTone.SUCCESS, ChartTone.DANGER),
                puntos.stream().map(ChartPointDto::tone).toList());
    }

    @Test
    void soloSaleSinFiltroDeActividad() {
        assertTrue(kpi.appliesTo(DashboardFilter.NONE));
        assertTrue(kpi.appliesTo(new DashboardFilter(6L, "COURT", null)));
        assertFalse(kpi.appliesTo(new DashboardFilter(null, null, DashboardActivity.PASSES)));
    }

    private void stubAlquileres() {
        when(dao.depositsIn(NOVIEMBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new RentalDepositDto(HOY.plusDays(1), RentalStatus.ACTIVE, FIANZA, null),
                new RentalDepositDto(HOY.minusDays(2), RentalStatus.ACTIVE, FIANZA, null),
                new RentalDepositDto(HOY.minusDays(5), RentalStatus.ACTIVE, FIANZA, new BigDecimal("120.50")),
                new RentalDepositDto(HOY.plusDays(3), RentalStatus.CANCELLED, FIANZA, null)));
    }

    @Test
    void sinAlquileresTodoEsCeroYLlevaAlListadoDeAlquileres() {
        when(dao.depositsIn(NOVIEMBRE, DashboardFilter.NONE)).thenReturn(List.of());

        KpiDto resultado = kpi.compute(NOVIEMBRE, DashboardFilter.NONE);

        assertTrue(resultado.chart().points().stream().allMatch(punto -> punto.value().signum() == 0));
        assertTrue(resultado.metrics().stream().allMatch(cifra -> cifra.value().signum() == 0));
        assertEquals("/rentals", resultado.detailPath());
    }

    @Test
    void lasCifrasSonAlquileresIngresosFianzasCobradasYLasQueFaltanPorRevisar() {
        stubAlquileres();
        when(dao.incomeByDay(NOVIEMBRE, DashboardFilter.NONE, HOY)).thenReturn(Map.of(
                LocalDate.of(2026, 11, 18), new BigDecimal("480.00"),
                LocalDate.of(2026, 11, 21), new BigDecimal("486.00")));

        List<KpiMetricDto> cifras = kpi.compute(NOVIEMBRE, DashboardFilter.NONE).metrics();

        assertEquals(List.of(
                KpiMetricDto.count("dashboard.metric.rentalsConfirmed", 3),
                KpiMetricDto.euros("dashboard.metric.rentalIncome", new BigDecimal("966.00")),
                KpiMetricDto.euros("dashboard.metric.depositsCollected", new BigDecimal("1500.00")),
                KpiMetricDto.euros("dashboard.metric.depositsUnreviewed", new BigDecimal("1000.00"))), cifras);
    }
}
