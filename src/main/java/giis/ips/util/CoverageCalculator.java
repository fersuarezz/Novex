package giis.ips.util;

import giis.ips.domain.model.team.CoverageDto;
import giis.ips.domain.model.team.DayCoverageDto;
import giis.ips.domain.model.team.TimeRangeDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Component
public class CoverageCalculator {

    private static final Set<DayOfWeek> OPENING_DAYS = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);

    private static final int MINUTES_PER_DAY = 24 * 60;

    private final int openingMinute;
    private final int closingMinute;
    private final int fullTimeMinutes;
    private final int partTimeMinutes;

    @Autowired
    public CoverageCalculator(
            @Value("${club.schedule.opening-time:07:00}") String openingTime,
            @Value("${club.schedule.closing-time:22:00}") String closingTime
    ) {
        this(LocalTime.parse(openingTime), LocalTime.parse(closingTime), WorkdayType.FULL_TIME.getDailyHours(), WorkdayType.PART_TIME.getDailyHours());
    }

    public CoverageCalculator(LocalTime openingTime, LocalTime closingTime, int fullTimeHours, int partTimeHours) {
        this.openingMinute = toMinutes(openingTime);
        this.closingMinute = toMinutes(closingTime);
        this.fullTimeMinutes = fullTimeHours * 60;
        this.partTimeMinutes = partTimeHours * 60;
    }

    public TimeRangeDto openingHours() {
        return range(openingMinute, closingMinute);
    }

    public List<DayOfWeek> openingDays() {
        return List.copyOf(OPENING_DAYS);
    }

    public CoverageDto calculate(List<WorkdayDto> workdays) {
        List<DayCoverageDto> days = OPENING_DAYS.stream()
                .map(day -> new DayCoverageDto(day, getGaps(day, workdays)))
                .toList();
        return new CoverageDto(days);
    }

    public Optional<LocalDate> firstUncoveredDate(List<WorkdayDto> workdays, LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1))
                .filter(date -> !isCoveredOn(workdays, date))
                .findFirst();
    }

    /**
     * Indica si las jornadas de {@code coverers} cubren todas las horas del turno {@code shift}
     * en el dia indicado. Solo se tienen en cuenta las horas en las que el club esta abierto.
     */
    public boolean isShiftCovered(WorkdayDto shift, List<WorkdayDto> coverers, DayOfWeek day) {
        if (!OPENING_DAYS.contains(day)) {
            return true;
        }
        int[] target = shift(shift);
        return getGaps(day, coverers).stream().noneMatch(gap -> overlaps(gap, target));
    }

    private static boolean overlaps(TimeRangeDto gap, int[] shift) {
        return toMinutes(gap.start()) < shift[1] && toMinutes(gap.end()) > shift[0];
    }

    private List<TimeRangeDto> getGaps(DayOfWeek day, List<WorkdayDto> workdays) {
        List<int[]> shifts = workdays.stream()
                .filter(w -> w.activeDays().contains(day))
                .map(this::shift)
                .sorted(Comparator.comparingInt(s -> s[0]))
                .toList();

        List<TimeRangeDto> gaps = new ArrayList<>();
        int coveredUntil = openingMinute;
        for (int[] shift : shifts) {
            if (coveredUntil >= closingMinute) {
                break;
            }
            if (shift[0] > coveredUntil) {
                gaps.add(range(coveredUntil, Math.min(shift[0], closingMinute)));
            }
            coveredUntil = Math.max(coveredUntil, shift[1]);
        }
        if (coveredUntil < closingMinute) {
            gaps.add(range(coveredUntil, closingMinute));
        }
        return gaps;
    }

    private int[] shift(WorkdayDto workday) {
        int start = toMinutes(workday.startHour());
        int duration = workday.type() == WorkdayType.FULL_TIME ? fullTimeMinutes : partTimeMinutes;
        return new int[] { start, Math.min(start + duration, MINUTES_PER_DAY) };
    }

    private static TimeRangeDto range(int startMinute, int endMinute) {
        return new TimeRangeDto(toTime(startMinute), toTime(endMinute));
    }

    private static int toMinutes(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    private static LocalTime toTime(int minutes) {
        return minutes >= MINUTES_PER_DAY ? LocalTime.MAX : LocalTime.of(minutes / 60, minutes % 60);
    }

    private boolean isCoveredOn(List<WorkdayDto> workdays, LocalDate date) {
        List<WorkdayDto> activeOnDate = workdays.stream()
                .filter(w -> w.isActiveOn(date))
                .toList();
        return calculate(activeOnDate).fullyCovered();
    }
}
