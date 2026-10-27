package giis.ips.service.dashboard;

import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardServiceImplTest {

    private static final LocalDate MITAD_DE_OCTUBRE = LocalDate.of(2026, 10, 15);
    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    /** Proveedor falso que anota los rangos con los que se le llama. */
    private static class FakeProvider implements KpiProvider {
        private final KpiKey key;
        final List<DateRange> receivedRanges = new ArrayList<>();

        FakeProvider(KpiKey key) {
            this.key = key;
        }

        @Override
        public KpiKey key() {
            return key;
        }

        @Override
        public KpiDto compute(DateRange range) {
            receivedRanges.add(range);
            return new KpiDto(key, List.of(), null, null);
        }
    }

    @Test
    void sinProveedoresElDashboardNoTieneKpis() {
        DashboardDto dashboard = new DashboardServiceImpl(List.of())
                .getDashboard(DashboardPeriod.MONTH, MITAD_DE_OCTUBRE);

        assertTrue(dashboard.kpis().isEmpty());
    }

    @Test
    void elDashboardIndicaElPeriodoYElRangoConsultados() {
        DashboardDto dashboard = new DashboardServiceImpl(List.of())
                .getDashboard(DashboardPeriod.MONTH, MITAD_DE_OCTUBRE);

        assertEquals(DashboardPeriod.MONTH, dashboard.period());
        assertEquals(OCTUBRE, dashboard.range());
    }

    @Test
    void cadaProveedorRecibeElRangoDelPeriodo() {
        FakeProvider estado = new FakeProvider(KpiKey.INCIDENT_STATUS);
        FakeProvider resolucion = new FakeProvider(KpiKey.INCIDENT_RESOLUTION_TIME);

        new DashboardServiceImpl(List.of(estado, resolucion)).getDashboard(DashboardPeriod.MONTH, MITAD_DE_OCTUBRE);

        assertEquals(List.of(OCTUBRE), estado.receivedRanges);
        assertEquals(List.of(OCTUBRE), resolucion.receivedRanges);
    }

    @Test
    void losKpisSalenOrdenadosPorSuClaveSeaCualSeaElOrdenDeRegistro() {
        DashboardServiceImpl service = new DashboardServiceImpl(List.of(
                new FakeProvider(KpiKey.INCIDENT_RESOLUTION_TIME),
                new FakeProvider(KpiKey.INCIDENT_STATUS)));

        List<KpiKey> orden = service.getDashboard(DashboardPeriod.WEEK, MITAD_DE_OCTUBRE).kpis().stream()
                .map(KpiDto::key)
                .toList();

        assertEquals(List.of(KpiKey.INCIDENT_STATUS, KpiKey.INCIDENT_RESOLUTION_TIME), orden);
    }

    @Test
    void dosProveedoresConLaMismaClaveSonUnError() {
        List<KpiProvider> duplicados = List.of(
                new FakeProvider(KpiKey.INCIDENT_STATUS),
                new FakeProvider(KpiKey.INCIDENT_STATUS));

        assertThrows(IllegalArgumentException.class, () -> new DashboardServiceImpl(duplicados));
    }

    @Test
    void elServicioSePuedeConsultarVariasVecesConRangosDistintos() {
        FakeProvider proveedor = new FakeProvider(KpiKey.INCIDENT_STATUS);
        DashboardServiceImpl service = new DashboardServiceImpl(List.of(proveedor));

        service.getDashboard(DashboardPeriod.YEAR, MITAD_DE_OCTUBRE);
        service.getDashboard(DashboardPeriod.WEEK, MITAD_DE_OCTUBRE);

        assertEquals(List.of(
                new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)),
                new DateRange(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 18))),
                proveedor.receivedRanges);
    }
}
