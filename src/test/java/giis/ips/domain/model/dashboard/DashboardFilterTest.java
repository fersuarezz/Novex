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
        assertTrue(new DashboardFilter(null, null).isEmpty());
    }

    @Test
    void elTipoEnBlancoDelDesplegableSignificaTodos() {
        assertNull(new DashboardFilter(null, "").facilityType());
        assertNull(new DashboardFilter(null, "  ").facilityType());
        assertTrue(new DashboardFilter(null, "").isEmpty());
    }

    @Test
    void conInstalacionOTipoNoEstaVacio() {
        assertFalse(new DashboardFilter(3L, null).isEmpty());
        assertFalse(new DashboardFilter(null, "POOL").isEmpty());
        assertEquals("POOL", new DashboardFilter(null, "POOL").facilityType());
    }
}
