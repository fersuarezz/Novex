package giis.ips.domain.model.facility.timeline;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * Calendario semanal de una instalación: de lunes a domingo, con las franjas de cada día ya colocadas en
 * horizontal para que las que coinciden en el tiempo no se tapen entre sí.
 *
 * @param weekStart lunes de la semana
 * @param startMin  minuto del día en que empieza el eje vertical, siempre una hora en punto
 * @param endMin    minuto del día en que termina el eje vertical, siempre una hora en punto
 */
public record FacilityTimeline(LocalDate weekStart, int startMin, int endMin, List<Day> days) {

    /**
     * Un día de la semana.
     *
     * @param open si el club abre ese día
     */
    public record Day(LocalDate date, boolean open, List<PlacedSlot> slots) {
    }

    /**
     * Franja con su sitio en el día.
     *
     * @param lane      columna que ocupa entre las que coinciden en el tiempo, desde 0
     * @param lanes     cuántas columnas hay en su grupo de franjas coincidentes
     * @param offsetMin minutos desde el inicio del eje
     */
    public record PlacedSlot(TimelineSlot slot, int lane, int lanes, int offsetMin, int lengthMin) {
    }

    /**
     * Lunes de la semana a la que pertenece la fecha.
     */
    public static LocalDate weekOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /**
     * Construye la semana de {@code weekStart}. El eje cubre el horario del club y se amplía si alguna franja
     * queda fuera de él.
     */
    public static FacilityTimeline of(LocalDate weekStart, List<TimelineSlot> slots, LocalTime opening,
                                      LocalTime closing, Predicate<DayOfWeek> isOpenDay) {
        LocalDate monday = weekOf(weekStart);
        int from = minuteOf(opening);
        int to = minuteOf(closing);
        for (TimelineSlot slot : slots) {
            from = Math.min(from, minuteOf(slot.start()));
            to = Math.max(to, minuteOf(slot.end()));
        }
        int axisStart = from / 60 * 60;
        int axisEnd = Math.min((to + 59) / 60 * 60, 24 * 60);

        List<Day> days = IntStream.range(0, 7)
                .mapToObj(monday::plusDays)
                .map(date -> new Day(date, isOpenDay.test(date.getDayOfWeek()), place(
                        slots.stream().filter(slot -> slot.date().equals(date)).toList(), axisStart)))
                .toList();
        return new FacilityTimeline(monday, axisStart, axisEnd, days);
    }

    public LocalDate weekEnd() {
        return weekStart.plusDays(6);
    }

    /**
     * Minutos que abarca el eje.
     */
    public int spanMin() {
        return endMin - startMin;
    }

    /**
     * Horas en punto con las que se marca el eje, de la primera a la última antes del final.
     */
    public List<LocalTime> hours() {
        return IntStream.range(0, spanMin() / 60)
                .mapToObj(i -> LocalTime.of(startMin / 60 + i, 0))
                .toList();
    }

    /**
     * Minutos desde el inicio del eje hasta la hora, o -1 si queda fuera de él.
     */
    public int offsetMin(LocalTime time) {
        int offset = minuteOf(time) - startMin;
        return offset < 0 || offset > spanMin() ? -1 : offset;
    }

    public boolean isEmpty() {
        return days.stream().allMatch(day -> day.slots().isEmpty());
    }

    private static List<PlacedSlot> place(List<TimelineSlot> daySlots, int axisStart) {
        List<TimelineSlot> sorted = daySlots.stream()
                .sorted(Comparator.comparing(TimelineSlot::start).thenComparing(TimelineSlot::end))
                .toList();
        List<PlacedSlot> placed = new ArrayList<>();
        List<TimelineSlot> group = new ArrayList<>();
        int groupEnd = 0;
        for (TimelineSlot slot : sorted) {
            if (!group.isEmpty() && minuteOf(slot.start()) >= groupEnd) {
                placed.addAll(placeGroup(group, axisStart));
                group.clear();
            }
            group.add(slot);
            groupEnd = Math.max(groupEnd, minuteOf(slot.end()));
        }
        placed.addAll(placeGroup(group, axisStart));
        return placed;
    }

    /**
     * Reparte en columnas las franjas de un grupo cuyos solapamientos se encadenan, ordenadas por inicio.
     */
    private static List<PlacedSlot> placeGroup(List<TimelineSlot> group, int axisStart) {
        List<Integer> laneEnds = new ArrayList<>();
        List<Integer> lanes = new ArrayList<>();
        for (TimelineSlot slot : group) {
            int lane = 0;
            while (lane < laneEnds.size() && laneEnds.get(lane) > minuteOf(slot.start())) lane++;
            if (lane == laneEnds.size()) laneEnds.add(0);
            laneEnds.set(lane, minuteOf(slot.end()));
            lanes.add(lane);
        }
        return IntStream.range(0, group.size())
                .mapToObj(i -> new PlacedSlot(group.get(i), lanes.get(i), laneEnds.size(),
                        minuteOf(group.get(i).start()) - axisStart,
                        minuteOf(group.get(i).end()) - minuteOf(group.get(i).start())))
                .toList();
    }

    private static int minuteOf(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }
}
