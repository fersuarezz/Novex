package giis.ips.domain.model.dashboard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardFilterTest {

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

}
