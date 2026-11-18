package giis.ips.service.dashboard;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.KpiDto;
import giis.ips.domain.model.dashboard.KpiKey;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.service.facility.FacilityDao;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import giis.ips.domain.model.dashboard.ComparedSeriesDto;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.ComparisonRequest;
import static org.junit.jupiter.api.Assertions.assertNull;

class DashboardServiceImplTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    /** Jueves 15 de octubre de 2026 */
    private static final Clock JUEVES = Clock.fixed(LocalDate.of(2026, 10, 15).atTime(12, 0).atZone(MADRID).toInstant(), MADRID);
    /** Lo que va de octubre hasta el jueves 15 incluido. */
    private static final DateRange OCTUBRE_HASTA_HOY = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15));

    private final FacilityDao facilityDao = mock(FacilityDao.class);

    /** Proveedor falso que anota los rangos y filtros con los que se le llama. */
    private static class FakeProvider implements KpiProvider {
        private final KpiKey key;
        private final DashboardActivity activity;
        final List<DateRange> receivedRanges = new ArrayList<>();
        final List<DashboardFilter> receivedFilters = new ArrayList<>();

        FakeProvider(KpiKey key) {
            this(key, null);
        }

        FakeProvider(KpiKey key, DashboardActivity activity) {
            this.key = key;
            this.activity = activity;
        }

        @Override
        public DashboardActivity activity() {
            return activity;
        }

        @Override
        public KpiKey key() {
            return key;
        }

        @Override
        public KpiDto compute(DateRange range, DashboardFilter filter) {
            receivedRanges.add(range);
            receivedFilters.add(filter);
            return new KpiDto(key, List.of(), null, null);
        }
    }

    private DashboardServiceImpl serviceWith(KpiProvider... providers) {
        return new DashboardServiceImpl(List.of(providers), facilityDao, JUEVES);
    }

    // --- Periodo en curso ---

    @Test
    void elMesVaDelDiaUnoHastaHoy() throws NotFoundException {
        DashboardDto dashboard = serviceWith().getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE);

        assertEquals(DashboardPeriod.MONTH, dashboard.period());
        assertEquals(OCTUBRE_HASTA_HOY, dashboard.range());
    }

    @Test
    void laSemanaVaDelLunesHastaHoy() throws NotFoundException {
        DashboardDto dashboard = serviceWith().getDashboard(DashboardPeriod.WEEK, DashboardFilter.NONE);

        assertEquals(new DateRange(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 15)), dashboard.range());
    }

    @Test
    void elAnioVaDelUnoDeEneroHastaHoy() throws NotFoundException {
        DashboardDto dashboard = serviceWith().getDashboard(DashboardPeriod.YEAR, DashboardFilter.NONE);

        assertEquals(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 10, 15)), dashboard.range());
    }

    // --- Proveedores ---

    @Test
    void sinProveedoresElDashboardNoTieneKpis() throws NotFoundException {
        assertTrue(serviceWith().getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE).kpis().isEmpty());
    }

    @Test
    void cadaProveedorRecibeElRangoYElFiltro() throws NotFoundException {
        FakeProvider estado = new FakeProvider(KpiKey.INCIDENT_STATUS);
        FakeProvider resolucion = new FakeProvider(KpiKey.INCIDENT_RESOLUTION_TIME);

        serviceWith(estado, resolucion).getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE);

        assertEquals(List.of(OCTUBRE_HASTA_HOY), estado.receivedRanges);
        assertEquals(List.of(OCTUBRE_HASTA_HOY), resolucion.receivedRanges);
        assertEquals(List.of(DashboardFilter.NONE), estado.receivedFilters);
    }

    @Test
    void losKpisSalenOrdenadosPorSuClaveSeaCualSeaElOrdenDeRegistro() throws NotFoundException {
        DashboardServiceImpl service = serviceWith(
                new FakeProvider(KpiKey.INCIDENT_RESOLUTION_TIME),
                new FakeProvider(KpiKey.REVENUE),
                new FakeProvider(KpiKey.INCIDENT_STATUS));

        List<KpiKey> orden = service.getDashboard(DashboardPeriod.WEEK, DashboardFilter.NONE).kpis().stream()
                .map(KpiDto::key)
                .toList();

        assertEquals(List.of(KpiKey.REVENUE, KpiKey.INCIDENT_STATUS, KpiKey.INCIDENT_RESOLUTION_TIME), orden);
    }

    @Test
    void unProveedorQueFallaSaleComoNoDisponibleYElRestoSeCalcula() throws NotFoundException {
        KpiProvider roto = new FakeProvider(KpiKey.REVENUE) {
            @Override
            public KpiDto compute(DateRange range, DashboardFilter filter) {
                throw new IllegalStateException("tabla cambiada");
            }
        };
        FakeProvider sano = new FakeProvider(KpiKey.INCIDENT_STATUS);

        List<KpiDto> kpis = serviceWith(roto, sano).getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE).kpis();

        assertEquals(KpiDto.unavailable(KpiKey.REVENUE), kpis.get(0));
        assertFalse(kpis.get(1).unavailable());
        assertEquals(List.of(OCTUBRE_HASTA_HOY), sano.receivedRanges);
    }

    @Test
    void alFiltrarPorActividadNoSalenLosKpisDeLaOtraYSiLosGenerales() throws NotFoundException {
        FakeProvider recaudacion = new FakeProvider(KpiKey.REVENUE);
        FakeProvider bonos = new FakeProvider(KpiKey.PASS_SALES, DashboardActivity.PASSES);
        FakeProvider cursos = new FakeProvider(KpiKey.COURSES, DashboardActivity.COURSES);
        DashboardFilter soloCursillos = new DashboardFilter(null, null, DashboardActivity.COURSES);

        List<KpiKey> kpis = serviceWith(recaudacion, bonos, cursos)
                .getDashboard(DashboardPeriod.MONTH, soloCursillos).kpis().stream()
                .map(KpiDto::key)
                .toList();

        assertEquals(List.of(KpiKey.REVENUE, KpiKey.COURSES), kpis);
        assertTrue(bonos.receivedFilters.isEmpty());
        assertEquals(List.of(soloCursillos), recaudacion.receivedFilters);
    }

    @Test
    void sinFiltroDeActividadSalenTodosLosKpis() throws NotFoundException {
        List<KpiDto> kpis = serviceWith(
                new FakeProvider(KpiKey.PASS_SALES, DashboardActivity.PASSES),
                new FakeProvider(KpiKey.COURSES, DashboardActivity.COURSES))
                .getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE).kpis();

        assertEquals(2, kpis.size());
    }

    @Test
    void dosProveedoresConLaMismaClaveSonUnError() {
        assertThrows(IllegalArgumentException.class, () -> serviceWith(
                new FakeProvider(KpiKey.INCIDENT_STATUS),
                new FakeProvider(KpiKey.INCIDENT_STATUS)));
    }

    // --- Filtros ---

    @Test
    void alFiltrarPorInstalacionSuTipoSustituyeAlDelFiltro() throws NotFoundException {
        FacilityDto piscina = new FacilityDto(1, "Piscina", new FacilityTypeDto("POOL", BookType.NONE), 40, null);
        when(facilityDao.getById(1)).thenReturn(Optional.of(piscina));
        FakeProvider proveedor = new FakeProvider(KpiKey.INCIDENT_STATUS);

        DashboardDto dashboard = serviceWith(proveedor)
                .getDashboard(DashboardPeriod.MONTH, new DashboardFilter(1L, "OTHER", DashboardActivity.PASSES));

        DashboardFilter esperado = new DashboardFilter(1L, "POOL", DashboardActivity.PASSES);
        assertEquals(esperado, dashboard.filter());
        assertEquals(List.of(esperado), proveedor.receivedFilters);
    }

    @Test
    void filtrarPorUnaInstalacionQueNoExisteEsUnError() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        NotFoundException e = assertThrows(NotFoundException.class,
                () -> serviceWith().getDashboard(DashboardPeriod.MONTH, new DashboardFilter(99L, null, null)));
        assertEquals("facility.notFound", e.getKey());
    }

    @Test
    void filtrarPorUnTipoQueNoExisteEsUnError() {
        when(facilityDao.existsTypeByName("SAUNA")).thenReturn(false);

        NotFoundException e = assertThrows(NotFoundException.class,
                () -> serviceWith().getDashboard(DashboardPeriod.MONTH, new DashboardFilter(null, "SAUNA", null)));
        assertEquals("facilityType.notFound", e.getKey());
    }

    @Test
    void unTipoExistenteLlegaTalCualALosProveedores() throws NotFoundException {
        when(facilityDao.existsTypeByName("POOL")).thenReturn(true);
        FakeProvider proveedor = new FakeProvider(KpiKey.PASS_SALES);

        serviceWith(proveedor).getDashboard(DashboardPeriod.YEAR, new DashboardFilter(null, "POOL", null));

        assertEquals(List.of(new DashboardFilter(null, "POOL", null)), proveedor.receivedFilters);
    }

    // --- Rango propio ---

    @Test
    void conUnRangoPropioNoHayPeriodoYSeCalculaSobreEseRango() throws NotFoundException {
        FakeProvider proveedor = new FakeProvider(KpiKey.INCIDENT_STATUS);
        DateRange rango = new DateRange(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 4, 2));

        DashboardDto dashboard = serviceWith(proveedor).getDashboardInRange(rango, DashboardFilter.NONE);

        assertNull(dashboard.period());
        assertEquals(rango, dashboard.range());
        assertEquals(List.of(rango), proveedor.receivedRanges);
    }

    @Test
    void elRangoDeUnPeriodoVaDesdeSuInicioHastaHoy() {
        assertEquals(OCTUBRE_HASTA_HOY, serviceWith().rangeOf(DashboardPeriod.MONTH));
    }

    // --- Comparación ---

    private static ComparisonRequest en(DateRange range, DashboardFilter filter) {
        return new ComparisonRequest(range, filter);
    }

    @Test
    void cadaElementoComparadoSeCalculaConSuFiltroYSuRango() throws NotFoundException {
        when(facilityDao.existsTypeByName("TENNIS")).thenReturn(true);
        FakeProvider proveedor = new FakeProvider(KpiKey.PASS_SALES);
        DashboardFilter bonos = new DashboardFilter(null, null, DashboardActivity.PASSES);
        DashboardFilter tenis = new DashboardFilter(null, "TENNIS", null);
        DateRange septiembre = new DateRange(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));

        ComparisonDto comparacion = serviceWith(proveedor).compare(List.of(
                en(OCTUBRE_HASTA_HOY, bonos), en(septiembre, tenis)));

        assertEquals(List.of(bonos, tenis), comparacion.series().stream().map(ComparedSeriesDto::filter).toList());
        assertEquals(List.of(OCTUBRE_HASTA_HOY, septiembre), comparacion.series().stream().map(ComparedSeriesDto::range).toList());
        assertEquals(List.of(bonos, tenis), proveedor.receivedFilters);
        assertEquals(List.of(OCTUBRE_HASTA_HOY, septiembre), proveedor.receivedRanges);
        assertNull(comparacion.commonRange());
    }

    @Test
    void siTodosLosElementosTienenElMismoRangoSeConoce() throws NotFoundException {
        ComparisonDto comparacion = serviceWith().compare(List.of(
                en(OCTUBRE_HASTA_HOY, DashboardFilter.NONE),
                en(OCTUBRE_HASTA_HOY, new DashboardFilter(null, null, DashboardActivity.PASSES))));

        assertEquals(OCTUBRE_HASTA_HOY, comparacion.commonRange());
    }

    @Test
    void alCompararUnaActividadNoSeCalculanLosKpisDeLaOtra() throws NotFoundException {
        FakeProvider bonos = new FakeProvider(KpiKey.PASS_SALES, DashboardActivity.PASSES);
        FakeProvider cursos = new FakeProvider(KpiKey.COURSES, DashboardActivity.COURSES);

        ComparisonDto comparacion = serviceWith(bonos, cursos).compare(List.of(
                en(OCTUBRE_HASTA_HOY, new DashboardFilter(null, null, DashboardActivity.PASSES)),
                en(OCTUBRE_HASTA_HOY, new DashboardFilter(null, null, DashboardActivity.COURSES))));

        assertEquals(List.of(KpiKey.PASS_SALES), keys(comparacion.series().get(0)));
        assertEquals(List.of(KpiKey.COURSES), keys(comparacion.series().get(1)));
        assertEquals(List.of(KpiKey.PASS_SALES, KpiKey.COURSES), comparacion.kpiKeys());
    }

    private static List<KpiKey> keys(ComparedSeriesDto series) {
        return series.kpis().stream().map(KpiDto::key).toList();
    }

    @Test
    void compararExigeEntreDosYSeisElementos() {
        ComparisonRequest todo = en(OCTUBRE_HASTA_HOY, DashboardFilter.NONE);

        assertThrows(IllegalArgumentException.class, () -> serviceWith().compare(List.of()));
        assertThrows(IllegalArgumentException.class, () -> serviceWith().compare(List.of(todo)));
        assertThrows(IllegalArgumentException.class,
                () -> serviceWith().compare(java.util.Collections.nCopies(7, todo)));
    }

    @Test
    void explorarAdmiteDesdeUnaCeldaHastaElCruceCompletoDeDosDimensiones() throws NotFoundException {
        ComparisonRequest todo = en(OCTUBRE_HASTA_HOY, DashboardFilter.NONE);

        assertEquals(1, serviceWith().explore(List.of(todo)).series().size());
        assertEquals(36, serviceWith().explore(java.util.Collections.nCopies(36, todo)).series().size());
        assertThrows(IllegalArgumentException.class, () -> serviceWith().explore(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> serviceWith().explore(java.util.Collections.nCopies(37, todo)));
    }

    @Test
    void compararConUnaInstalacionQueNoExisteEsUnError() {
        when(facilityDao.getById(99)).thenReturn(Optional.empty());

        NotFoundException e = assertThrows(NotFoundException.class, () -> serviceWith().compare(List.of(
                en(OCTUBRE_HASTA_HOY, DashboardFilter.NONE), en(OCTUBRE_HASTA_HOY, new DashboardFilter(99L, null, null)))));
        assertEquals("facility.notFound", e.getKey());
    }
}
