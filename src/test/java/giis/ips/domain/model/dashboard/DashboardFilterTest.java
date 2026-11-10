package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardFilterTest {

    @Test
    void sinFiltrosEstaVacio() {
        assertTrue(DashboardFilter.NONE.isEmpty());
        assertTrue(new DashboardFilter(null, null, null).isEmpty());
    }

    @Test
    void elTipoEnBlancoDelDesplegableSignificaTodos() {
        assertNull(new DashboardFilter(null, "", null).facilityType());
        assertNull(new DashboardFilter(null, "  ", null).facilityType());
        assertTrue(new DashboardFilter(null, "", null).isEmpty());
    }

    @Test
    void conInstalacionOTipoNoEstaVacio() {
        assertFalse(new DashboardFilter(3L, null, null).isEmpty());
        assertFalse(new DashboardFilter(null, "POOL", null).isEmpty());
        assertEquals("POOL", new DashboardFilter(null, "POOL", null).facilityType());
        assertFalse(new DashboardFilter(null, null, DashboardActivity.PASSES).isEmpty());
    }

    @Test
    void sinActividadIncluyeTodasYConActividadSoloLaElegida() {
        assertTrue(DashboardFilter.NONE.includes(DashboardActivity.PASSES));
        assertTrue(DashboardFilter.NONE.includes(DashboardActivity.COURSES));

        DashboardFilter cursillos = new DashboardFilter(null, null, DashboardActivity.COURSES);
        assertTrue(cursillos.includes(DashboardActivity.COURSES));
        assertFalse(cursillos.includes(DashboardActivity.PASSES));
    }

    @Test
    void cambiarLaInstalacionConservaLaActividad() {
        assertEquals(new DashboardFilter(1L, "POOL", DashboardActivity.PASSES),
                new DashboardFilter(null, "OTHER", DashboardActivity.PASSES).withFacility(1L, "POOL"));
    }
}
