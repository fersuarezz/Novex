package giis.ips.domain.model.facility.timeline;

import giis.ips.domain.model.facility.timeline.FacilityTimeline.PlacedSlot;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacilityTimelineTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final LocalTime OPENING = LocalTime.of(8, 0);
    private static final LocalTime CLOSING = LocalTime.of(22, 0);

    private static TimelineSlot slot(LocalDate date, String title, int startHour, int endHour) {
        return new TimelineSlot(SlotKind.COURSE, title, null, date, LocalTime.of(startHour, 0),
                LocalTime.of(endHour, 0), 10);
    }

    private static FacilityTimeline of(TimelineSlot... slots) {
        return FacilityTimeline.of(MONDAY, List.of(slots), OPENING, CLOSING, day -> day != DayOfWeek.SUNDAY);
    }

    @Test
    void laSemanaEmpiezaElLunesYTieneSieteDias() {
        FacilityTimeline timeline = FacilityTimeline.of(LocalDate.of(2026, 11, 5), List.of(), OPENING, CLOSING, d -> true);

        assertEquals(MONDAY, timeline.weekStart());
        assertEquals(LocalDate.of(2026, 11, 8), timeline.weekEnd());
        assertEquals(7, timeline.days().size());
        assertEquals(MONDAY, timeline.days().get(0).date());
        assertEquals(DayOfWeek.SUNDAY, timeline.days().get(6).date().getDayOfWeek());
    }

    @Test
    void weekOfDevuelveElLunesDeLaSemana() {
        assertEquals(MONDAY, FacilityTimeline.weekOf(MONDAY));
        assertEquals(MONDAY, FacilityTimeline.weekOf(LocalDate.of(2026, 11, 8)));
        assertEquals(LocalDate.of(2026, 11, 9), FacilityTimeline.weekOf(LocalDate.of(2026, 11, 9)));
    }

    @Test
    void elEjeCubreElHorarioDelClub() {
        FacilityTimeline timeline = of();

        assertEquals(8 * 60, timeline.startMin());
        assertEquals(22 * 60, timeline.endMin());
        assertEquals(14 * 60, timeline.spanMin());
        assertEquals(14, timeline.hours().size());
        assertEquals(LocalTime.of(8, 0), timeline.hours().get(0));
        assertEquals(LocalTime.of(21, 0), timeline.hours().get(13));
    }

    @Test
    void elEjeSeAmpliaSiUnaFranjaQuedaFueraDelHorario() {
        FacilityTimeline timeline = FacilityTimeline.of(MONDAY, List.of(
                new TimelineSlot(SlotKind.COURSE, "Madrugón", null, MONDAY, LocalTime.of(6, 30), LocalTime.of(7, 30), 5),
                new TimelineSlot(SlotKind.COURSE, "Noche", null, MONDAY, LocalTime.of(22, 0), LocalTime.of(23, 15), 5)),
                OPENING, CLOSING, d -> true);

        assertEquals(6 * 60, timeline.startMin());
        assertEquals(24 * 60, timeline.endMin());
    }

    @Test
    void marcaLosDiasEnQueElClubNoAbre() {
        FacilityTimeline timeline = of();

        assertTrue(timeline.days().get(5).open());
        assertFalse(timeline.days().get(6).open());
    }

    @Test
    void colocaCadaFranjaEnSuDiaConSuPosicion() {
        FacilityTimeline timeline = of(slot(MONDAY.plusDays(2), "Natación", 10, 12));

        assertTrue(timeline.days().get(0).slots().isEmpty());
        PlacedSlot placed = timeline.days().get(2).slots().get(0);
        assertEquals("Natación", placed.slot().title());
        assertEquals(2 * 60, placed.offsetMin());
        assertEquals(2 * 60, placed.lengthMin());
        assertEquals(0, placed.lane());
        assertEquals(1, placed.lanes());
        assertFalse(timeline.isEmpty());
    }

    @Test
    void sinFranjasElCalendarioEstaVacio() {
        assertTrue(of().isEmpty());
    }

    @Test
    void lasFranjasQueCoincidenSeRepartenEnColumnas() {
        FacilityTimeline timeline = of(slot(MONDAY, "A", 10, 12), slot(MONDAY, "B", 11, 13));

        List<PlacedSlot> slots = timeline.days().get(0).slots();
        assertEquals(0, slots.get(0).lane());
        assertEquals(1, slots.get(1).lane());
        assertEquals(2, slots.get(0).lanes());
        assertEquals(2, slots.get(1).lanes());
    }

    @Test
    void unaFranjaQueEmpiezaCuandoOtraAcabaReutilizaLaColumna() {
        FacilityTimeline timeline = of(slot(MONDAY, "A", 10, 11), slot(MONDAY, "B", 11, 12));

        List<PlacedSlot> slots = timeline.days().get(0).slots();
        assertEquals(0, slots.get(0).lane());
        assertEquals(0, slots.get(1).lane());
        assertEquals(1, slots.get(0).lanes());
        assertEquals(1, slots.get(1).lanes());
    }

    @Test
    void cadaGrupoDeFranjasCoincidentesTieneSusPropiasColumnas() {
        FacilityTimeline timeline = of(slot(MONDAY, "A", 9, 11), slot(MONDAY, "B", 10, 12), slot(MONDAY, "C", 15, 16));

        List<PlacedSlot> slots = timeline.days().get(0).slots();
        assertEquals(2, slots.get(0).lanes());
        assertEquals(1, slots.get(2).lanes());
        assertEquals(0, slots.get(2).lane());
    }

    @Test
    void reutilizaLaColumnaLibreAlSolaparseTresFranjas() {
        FacilityTimeline timeline = of(slot(MONDAY, "A", 9, 10), slot(MONDAY, "B", 9, 12), slot(MONDAY, "C", 10, 11));

        List<PlacedSlot> slots = timeline.days().get(0).slots();
        assertEquals(0, slots.get(0).lane());
        assertEquals(1, slots.get(1).lane());
        assertEquals(0, slots.get(2).lane());
        assertEquals(2, slots.get(2).lanes());
    }

    @Test
    void offsetMinCuentaDesdeElInicioDelEje() {
        FacilityTimeline timeline = of();

        assertEquals(0, timeline.offsetMin(LocalTime.of(8, 0)));
        assertEquals(150, timeline.offsetMin(LocalTime.of(10, 30)));
        assertEquals(-1, timeline.offsetMin(LocalTime.of(7, 59)));
        assertEquals(-1, timeline.offsetMin(LocalTime.of(22, 1)));
    }
}
