package giis.ips.service.facility;

import giis.ips.config.ClubHours;
import giis.ips.domain.model.facility.timeline.FacilityTimeline;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacilityTimelineServiceImplTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final ClubHours HOURS = new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0));

    private static TimelineSlot slot(String title) {
        return new TimelineSlot(SlotKind.COURSE, title, null, MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), 5);
    }

    @Test
    void juntaLasFranjasDeTodasLasFuentesDeLaSemanaPedida() {
        FacilityOccupancySource una = (facilityId, from, to, forAdmin) -> facilityId == 7 && from.equals(MONDAY)
                && to.equals(MONDAY.plusDays(6)) ? List.of(slot("Curso")) : List.of();
        FacilityOccupancySource otra = (facilityId, from, to, forAdmin) -> List.of(slot("Otra cosa"));
        FacilityTimelineService service = new FacilityTimelineServiceImpl(List.of(una, otra), HOURS);

        FacilityTimeline timeline = service.getWeek(7, LocalDate.of(2026, 11, 4), false);

        assertEquals(MONDAY, timeline.weekStart());
        assertEquals(2, timeline.days().get(0).slots().size());
    }

    @Test
    void indicaALasFuentesSiQuienMiraEsAdministrador() {
        FacilityOccupancySource fuente = (facilityId, from, to, forAdmin) ->
                List.of(slot(forAdmin ? "Para el administrador" : "Para los demás"));
        FacilityTimelineService service = new FacilityTimelineServiceImpl(List.of(fuente), HOURS);

        assertEquals("Para el administrador",
                service.getWeek(1, MONDAY, true).days().get(0).slots().get(0).slot().title());
        assertEquals("Para los demás",
                service.getWeek(1, MONDAY, false).days().get(0).slots().get(0).slot().title());
    }

    @Test
    void sinFuentesElCalendarioEstaVacioYUsaElHorarioDelClub() {
        FacilityTimeline timeline = new FacilityTimelineServiceImpl(List.of(), HOURS).getWeek(1, MONDAY, false);

        assertTrue(timeline.isEmpty());
        assertEquals(8 * 60, timeline.startMin());
        assertEquals(22 * 60, timeline.endMin());
        assertTrue(timeline.days().get(5).open());
        assertFalse(timeline.days().get(6).open());
    }
}
