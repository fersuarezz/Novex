package giis.ips.service.course;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.NewCourseDto;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;

/**
 * Reglas de un curso nuevo que se comprueban solo con sus propios datos.
 */
@Component
public class CourseValidator {

    static final int MAX_NAME_LENGTH = 150;
    static final Set<Integer> ALLOWED_DURATIONS_MIN = Set.of(60, 120);

    private final ClubHours clubHours;
    private final Clock clock;

    public CourseValidator(ClubHours clubHours, Clock clock) {
        this.clubHours = clubHours;
        this.clock = clock;
    }

    public void validate(NewCourseDto course) throws ValidationException {
        validateName(course.name());
        CourseSchedule schedule = course.schedule();
        validateDates(schedule);
        validateDays(schedule);
        validateSessionTime(schedule);
        if (course.capacity() <= 0)
            throw new ValidationException("course.invalidCapacity");
    }

    private void validateName(String name) throws ValidationException {
        if (name == null || name.isBlank())
            throw new ValidationException("course.nameRequired");
        if (name.length() > MAX_NAME_LENGTH)
            throw new ValidationException("course.nameTooLong", MAX_NAME_LENGTH);
    }

    private void validateDates(CourseSchedule schedule) throws ValidationException {
        if (schedule.endDate().isBefore(schedule.startDate()))
            throw new ValidationException("course.invalidDates");
        if (schedule.startDate().isBefore(LocalDate.now(clock)))
            throw new ValidationException("course.pastStartDate");
    }

    private void validateDays(CourseSchedule schedule) throws ValidationException {
        if (schedule.days().isEmpty() || !schedule.days().stream().allMatch(clubHours::isOpenOn))
            throw new ValidationException("course.invalidDays");
        if (schedule.sessionDates().findAny().isEmpty())
            throw new ValidationException("course.noSessions");
    }

    private void validateSessionTime(CourseSchedule schedule) throws ValidationException {
        if (!ALLOWED_DURATIONS_MIN.contains(schedule.durationMin()))
            throw new ValidationException("course.invalidDuration");

        long endSecond = schedule.startTime().toSecondOfDay() + schedule.durationMin() * 60L;
        if (schedule.startTime().isBefore(clubHours.opening()) || endSecond > clubHours.closing().toSecondOfDay())
            throw new ValidationException("course.outsideClubHours", clubHours.opening(), clubHours.closing());
    }
}
