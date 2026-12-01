package giis.ips.controller.dashboard;

import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonRequest;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AxisTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
    private static final ComparisonRequest BASE = new ComparisonRequest(OCTUBRE, new DashboardFilter(null, "POOL", null));

    @Test
    void sinRepetidasNiMalFormadasYConUnMaximoDeSeis() {
        assertEquals(List.of("1", "2"), Axis.of(CompareBy.FACILITY, Arrays.asList("1", null, "", "x", "1", "2")).picks());
        assertEquals(6, Axis.of(CompareBy.FACILITY, List.of("1", "2", "3", "4", "5", "6", "7")).picks().size());
        assertEquals(List.of(), Axis.of(CompareBy.TYPE, null).picks());
    }

    @Test
    void unRangoSeCodificaYSeLee() {
        DateRange enero = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        Axis axis = Axis.of(CompareBy.PERIOD, List.of(Axis.encode(enero), "2026-13-01_2026-13-02", "2026-01-01"));

        assertEquals(List.of("2026-01-01_2026-01-31"), axis.picks());
        assertEquals(List.of(enero), axis.ranges());
    }

    @Test
    void cadaDimensionPisaSoloLoSuyo() {
        DateRange enero = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));

        assertEquals(new ComparisonRequest(OCTUBRE, new DashboardFilter(3L, "POOL", null)),
                Axis.of(CompareBy.FACILITY, List.of("3")).apply(BASE, "3"));
        assertEquals(new ComparisonRequest(OCTUBRE, new DashboardFilter(null, "TENNIS", null)),
                Axis.of(CompareBy.TYPE, List.of("TENNIS")).apply(BASE, "TENNIS"));
        assertEquals(new ComparisonRequest(OCTUBRE, new DashboardFilter(null, "POOL", DashboardActivity.COURSES)),
                Axis.of(CompareBy.ACTIVITY, List.of("COURSES")).apply(BASE, "COURSES"));
        assertEquals(new ComparisonRequest(enero, BASE.filter()),
                Axis.of(CompareBy.PERIOD, List.of(Axis.encode(enero))).apply(BASE, Axis.encode(enero)));
    }

    @Test
    void dosDimensionesSeCruzanSiNoSePisan() {
        Axis instalaciones = new Axis(CompareBy.FACILITY, List.of());
        Axis tipos = new Axis(CompareBy.TYPE, List.of());
        Axis actividad = new Axis(CompareBy.ACTIVITY, List.of());
        Axis periodos = new Axis(CompareBy.PERIOD, List.of());

        assertFalse(instalaciones.crossesWith(instalaciones));
        assertFalse(instalaciones.crossesWith(tipos));
        assertFalse(tipos.crossesWith(instalaciones));
        assertTrue(instalaciones.crossesWith(actividad));
        assertTrue(tipos.crossesWith(periodos));
        assertTrue(actividad.crossesWith(periodos));
    }
}
