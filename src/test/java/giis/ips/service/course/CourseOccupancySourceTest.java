package giis.ips.service.course;

import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.facility.timeline.SlotKind;
import giis.ips.domain.model.facility.timeline.TimelineSlot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseOccupancySourceTest {

    @Mock
    private CourseService courseService;

    @InjectMocks
    private CourseOccupancySource source;

    private static CourseDto course(String name, LocalDate start, LocalDate end, DayOfWeek... days) {
        CourseSchedule schedule = new CourseSchedule(start, end, LocalTime.of(10, 0), 120, EnumSet.copyOf(List.of(days)));
        return new CourseDto(1, name, schedule, 12, 4, "Piscina", 3L, "Ana Pérez", 5, 0);
    }

    @Test
    void generaUnaFranjaPorSesionDentroDelPeriodo() {
        when(courseService.listCoursesByFacility(4)).thenReturn(List.of(course("Natación",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)));

        List<TimelineSlot> slots = source.slots(4, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 8), false);

        assertEquals(2, slots.size());
        TimelineSlot first = slots.get(0);
        assertEquals(SlotKind.COURSE, first.kind());
        assertEquals("Natación", first.title());
        assertEquals("Ana Pérez", first.detail());
        assertEquals(LocalDate.of(2026, 11, 2), first.date());
        assertEquals(LocalTime.of(10, 0), first.start());
        assertEquals(LocalTime.of(12, 0), first.end());
        assertEquals(12, first.seats());
        assertEquals(LocalDate.of(2026, 11, 4), slots.get(1).date());
    }

    @Test
    void noGeneraFranjaParaLasSesionesCanceladas() {
        when(courseService.listCoursesByFacility(4)).thenReturn(List.of(course("Natación",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31), DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)));
        when(courseService.listCancelledSessions(4, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 8)))
                .thenReturn(Map.of(1L, Set.of(LocalDate.of(2026, 11, 2))));

        List<TimelineSlot> slots = source.slots(4, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 8), false);

        assertEquals(1, slots.size());
        assertEquals(LocalDate.of(2026, 11, 4), slots.get(0).date());
    }

    @Test
    void ignoraLosCursosQueNoTienenSesionesEnElPeriodo() {
        when(courseService.listCoursesByFacility(4)).thenReturn(List.of(
                course("Terminado", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 30), DayOfWeek.MONDAY),
                course("Futuro", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), DayOfWeek.MONDAY)));

        assertTrue(source.slots(4, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 8), false).isEmpty());
    }
}
