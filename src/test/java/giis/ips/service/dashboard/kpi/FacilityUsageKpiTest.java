package giis.ips.service.dashboard.kpi;

import giis.ips.domain.model.dashboard.ChartPointDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.service.dashboard.UsageStatsDao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FacilityUsageKpiTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    private final UsageStatsDao dao = mock(UsageStatsDao.class);
    private final FacilityUsageKpi kpi = new FacilityUsageKpi(dao);

    @Test
    void laMediaPorSocioReparteLasReservasEntreLosSociosActivos() {
        when(dao.bookingsByFacility(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new FacilityUsageDto(3, "Gimnasio", 0),
                new FacilityUsageDto(1, "Piscina", 2),
                new FacilityUsageDto(2, "Padel", 1)));
        when(dao.countActiveMembers()).thenReturn(2L);

        KpiDto resultado = kpi.compute(OCTUBRE, DashboardFilter.NONE);

        assertEquals(BigDecimal.valueOf(3), resultado.metrics().get(0).value());
        assertEquals(new BigDecimal("1.5"), resultado.metrics().get(1).value());
    }

    @Test
    void cadaBarraLlevaALaFichaDeSuInstalacionDeMayorAMenorUso() {
        when(dao.bookingsByFacility(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of(
                new FacilityUsageDto(3, "Gimnasio", 0),
                new FacilityUsageDto(1, "Piscina", 2)));
        when(dao.countActiveMembers()).thenReturn(4L);

        List<ChartPointDto> puntos = kpi.compute(OCTUBRE, DashboardFilter.NONE).chart().points();

        assertEquals(List.of(
                ChartPointDto.literal("Piscina", BigDecimal.valueOf(2), "/facilities/1"),
                ChartPointDto.literal("Gimnasio", BigDecimal.ZERO, "/facilities/3")), puntos);
    }

    @Test
    void sinSociosNoHayMedia() {
        when(dao.bookingsByFacility(OCTUBRE, DashboardFilter.NONE)).thenReturn(List.of());
        when(dao.countActiveMembers()).thenReturn(0L);

        assertNull(kpi.compute(OCTUBRE, DashboardFilter.NONE).metrics().get(1).value());
    }

    @Test
    void lasReservasSonActividadDeBonos() {
        assertEquals(DashboardActivity.PASSES, kpi.activity());
    }
}
