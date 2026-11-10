package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardDtoTest {

    private static final DateRange RANGO = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
    private static final DashboardFilter SIN_FILTROS = new DashboardFilter(null, null, null);

    @Test
    void kpisWithChartDejaFueraLosQueSoloTienenCifrasYLosQueHanFallado() {
        KpiDto conGrafica = new KpiDto(KpiKey.REVENUE, List.of(), new ChartDto(ChartType.SEGMENTED, KpiUnit.EUR, List.of()), null);
        KpiDto soloCifras = new KpiDto(KpiKey.INCIDENT_RESOLUTION_TIME, List.of(), null, null);
        KpiDto fallido = KpiDto.unavailable(KpiKey.COURSES);

        DashboardDto dashboard = new DashboardDto(DashboardPeriod.MONTH, RANGO, SIN_FILTROS,
                List.of(conGrafica, soloCifras, fallido));

        assertEquals(List.of(conGrafica), dashboard.kpisWithChart());
    }
}
