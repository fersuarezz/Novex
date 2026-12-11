package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SqlFilterTest {

    @Test
    void sobreUnTipoIgnoraLaInstalacion() {
        SqlFilter filter = SqlFilter.onFacilityType(new DashboardFilter(3L, "POOL", null), "ps.facility_type");

        assertEquals(" AND ps.facility_type = ?", filter.sql());
        assertEquals(List.of("POOL"), filter.args());
    }

    @Test
    void losParametrosDelFiltroVanDetrasDeLosDeLaConsulta() {
        LocalDate desde = LocalDate.of(2026, 10, 1);
        LocalDate hasta = LocalDate.of(2026, 10, 31);

        Object[] args = SqlFilter.onFacility(new DashboardFilter(null, "POOL", null), "f.id", "f.type").argsAfter(desde, hasta);

        assertArrayEquals(new Object[]{desde, hasta, "POOL"}, args);
    }
}
