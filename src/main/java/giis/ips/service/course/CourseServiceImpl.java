package giis.ips.service.course;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.client.ClientDao;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.workday.WorkdayDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class CourseServiceImpl implements CourseService {

    private final static Logger logger = LoggerFactory.getLogger(CourseServiceImpl.class);

    private final CourseDao courseDao;
    private final CourseSubscriptionDao subscriptionDao;
    private final FacilityDao facilityDao;
    private final EmployeeDao employeeDao;
    private final ClientDao clientDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceRequestDao;
    private final CourseValidator validator;
    private final Clock clock;

    @Override
    public long createCourse(NewCourseDto course) throws ApplicationException {
        logger.info("Creating course '{}' in facility {} with instructor {}",
                course.name(), course.facilityId(), course.instructorId());

        validator.validate(course);
        FacilityDto facility = validateFacility(course);
        EmployeeDto instructor = employeeDao.getActiveInstructorById(course.instructorId())
                .orElseThrow(() -> new ValidationException("course.instructorNotFound"));

        CourseSchedule schedule = course.schedule();
        validateInstructorWorks(instructor, schedule);
        validateInstructorNotAbsent(instructor, schedule);
        validateNoOverlap(courseDao.findByInstructorBetween(instructor.id(), schedule.startDate(), schedule.endDate()),
                schedule, "course.instructorBusy");
        validateFacilityShare(facility, course,
                courseDao.findByFacilityBetween(course.facilityId(), schedule.startDate(), schedule.endDate()));

        return courseDao.insert(course);
    }

    @Override
    @Transactional(readOnly = true)
    public SeatAvailability availableSeats(long facilityId, CourseSchedule schedule) throws ApplicationException {
        FacilityDto facility = facilityDao.getById(facilityId)
                .orElseThrow(() -> new ValidationException("course.facilityNotFound"));
        if (schedule.endDate().isBefore(schedule.startDate()))
            throw new ValidationException("course.invalidDates");
        if (schedule.days().isEmpty())
            throw new ValidationException("course.invalidDays");

        List<CourseDto> overlapping = overlapping(
                courseDao.findByFacilityBetween(facilityId, schedule.startDate(), schedule.endDate()), schedule);
        int available = facility.capacity();
        if (!overlapping.isEmpty()) {
            available = facility.type().allowsConcurrentCourses()
                    ? facility.capacity() - seatLoads(schedule, overlapping).stream().mapToInt(SeatLoad::seats).max().orElse(0)
                    : 0;
        }
        return new SeatAvailability(facility.capacity(), Math.max(available, 0),
                overlapping.stream().map(CourseDto::name).distinct().toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listCourses() {
        return courseDao.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listCoursesByFacility(long facilityId) {
        return courseDao.findByFacility(facilityId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listAvailableFor(long clientId) {
        LocalDate today = LocalDate.now(clock);
        Set<Long> subscribed = subscriptionDao.findCurrentByClient(clientId).stream()
                .map(CourseSubscriptionDto::courseId)
                .collect(Collectors.toSet());
        return courseDao.findAll().stream()
                .filter(course -> !course.hasEnded(today) && !subscribed.contains(course.id()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDto> listInstructors() {
        return employeeDao.getActiveInstructors();
    }

    @Override
    public SubscriptionStatus enroll(long courseId, long clientId) throws ApplicationException {
        logger.info("Client {} enrolling in course {}", clientId, courseId);

        CourseDto course = lockCourse(courseId);
        requireActiveClient(clientId);
        if (course.hasEnded(LocalDate.now(clock)))
            throw new ValidationException("course.ended");
        if (subscriptionDao.findCurrent(courseId, clientId).isPresent())
            throw new ValidationException("course.alreadySubscribed");

        // Si hay alguien esperando no se salta la cola aunque quede una plaza libre
        SubscriptionStatus status = course.hasFreeSeat() && course.waiting() == 0
                ? SubscriptionStatus.ACTIVE
                : SubscriptionStatus.WAITLIST;
        subscriptionDao.insert(courseId, clientId, status);
        logger.info("Client {} enrolled in course {} with status {}", clientId, courseId, status);
        return status;
    }

    @Override
    public void unsubscribe(long courseId, long clientId) throws ApplicationException {
        logger.info("Client {} unsubscribing from course {}", clientId, courseId);

        lockCourse(courseId);
        CourseSubscriptionDto subscription = subscriptionDao.findCurrent(courseId, clientId)
                .orElseThrow(() -> new ValidationException("course.notSubscribed"));
        if (!subscriptionDao.cancel(subscription.id()))
            throw new ValidationException("course.notSubscribed");

        if (subscription.status() == SubscriptionStatus.ACTIVE)
            promoteNextWaiting(courseId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientCourseDto> listMine(long clientId) {
        return subscriptionDao.findCurrentByClient(clientId).stream()
                .map(this::toClientCourse)
                .toList();
    }

    private ClientCourseDto toClientCourse(CourseSubscriptionDto subscription) {
        CourseDto course = courseDao.findById(subscription.courseId())
                .orElseThrow(() -> new IllegalStateException(
                        "Curso " + subscription.courseId() + " de la inscripción " + subscription.id() + " no encontrado"));
        Integer position = subscription.status() == SubscriptionStatus.WAITLIST
                ? subscriptionDao.waitlistPosition(subscription)
                : null;
        return new ClientCourseDto(course, subscription.status(), position);
    }

    private void promoteNextWaiting(long courseId) {
        subscriptionDao.findFirstWaiting(courseId).ifPresent(next -> {
            if (!subscriptionDao.activate(next.id()))
                throw new IllegalStateException("No se pudo activar la inscripción " + next.id());
            logger.info("Client {} promoted from the waiting list of course {}", next.clientId(), courseId);
        });
    }

    private CourseDto lockCourse(long courseId) throws NotFoundException {
        return courseDao.findByIdForUpdate(courseId)
                .orElseThrow(() -> new NotFoundException("course.notFound"));
    }

    private void requireActiveClient(long clientId) throws NotFoundException {
        if (!clientDao.existsActive(clientId))
            throw new NotFoundException("user.notFound");
    }

    private FacilityDto validateFacility(NewCourseDto course) throws ValidationException {
        FacilityDto facility = facilityDao.getById(course.facilityId())
                .orElseThrow(() -> new ValidationException("course.facilityNotFound"));
        if (course.capacity() > facility.capacity())
            throw new ValidationException("course.capacityExceedsFacility", facility.capacity());
        return facility;
    }

    /**
     * Comprueba que el curso pueda compartir la instalación con los eventos que coinciden con él: si el tipo
     * de instalación no admite varios cursos a la vez, no puede coincidir con ninguno; si los admite, en
     * ningún momento las plazas de los eventos simultáneos pueden sumar más que el aforo.
     */
    private void validateFacilityShare(FacilityDto facility, NewCourseDto course, List<CourseDto> existing)
            throws ValidationException {
        List<CourseDto> overlapping = overlapping(existing, course.schedule());
        if (overlapping.isEmpty())
            return;
        if (!facility.type().allowsConcurrentCourses())
            throw new ValidationException("course.facilityBusy", overlapping.get(0).name());

        for (SeatLoad load : seatLoads(course.schedule(), overlapping)) {
            if (course.capacity() + load.seats() > facility.capacity())
                throw new ValidationException("course.facilityCapacityExceeded", load.date(), load.time(),
                        facility.capacity());
        }
    }

    private static List<CourseDto> overlapping(List<CourseDto> existing, CourseSchedule schedule) {
        return existing.stream()
                .filter(other -> other.schedule().overlaps(schedule))
                .toList();
    }

    /**
     * Plazas que ocupan los otros cursos en cada instante en que puede alcanzarse un máximo durante las sesiones
     * del horario. La ocupación solo sube cuando empieza una sesión, así que basta mirar esos instantes.
     */
    private static List<SeatLoad> seatLoads(CourseSchedule schedule, List<CourseDto> overlapping) {
        List<SeatLoad> loads = new ArrayList<>();
        for (LocalDate date : schedule.sessionDates().toList()) {
            List<CourseDto> sameDay = overlapping.stream()
                    .filter(other -> other.schedule().occursOn(date))
                    .toList();
            Stream.concat(Stream.of(schedule.startTime()),
                            sameDay.stream().map(other -> other.schedule().startTime()))
                    .filter(schedule::isRunningAt)
                    .forEach(time -> loads.add(new SeatLoad(date, time, sameDay.stream()
                            .filter(other -> other.schedule().isRunningAt(time))
                            .mapToInt(CourseDto::capacity)
                            .sum())));
        }
        return loads;
    }

    private record SeatLoad(LocalDate date, LocalTime time, int seats) {
    }

    /**
     * Comprueba que el entrenador tenga turno durante todas las sesiones del curso.
     */
    private void validateInstructorWorks(EmployeeDto instructor, CourseSchedule schedule) throws ValidationException {
        List<WorkdayDto> workdays = workdayDao.getActiveBetween(List.of(instructor.id()),
                schedule.startDate(), schedule.endDate());
        LocalDate firstUncovered = schedule.sessionDates()
                .filter(date -> workdays.stream().noneMatch(w -> w.worksOn(date)
                        && w.covers(schedule.startTime(), schedule.endTime())))
                .findFirst()
                .orElse(null);
        if (firstUncovered != null)
            throw new ValidationException("course.instructorNotWorking", firstUncovered);
    }

    private void validateInstructorNotAbsent(EmployeeDto instructor, CourseSchedule schedule)
            throws ValidationException {
        List<AbsenceRequestDto> absences = absenceRequestDao.findOverlapping(List.of(instructor.id()),
                AbsenceStatus.APPROVED, schedule.startDate(), schedule.endDate());
        LocalDate firstAbsence = schedule.sessionDates()
                .filter(date -> absences.stream().anyMatch(a -> !date.isBefore(a.startDate()) && !date.isAfter(a.endDate())))
                .findFirst()
                .orElse(null);
        if (firstAbsence != null)
            throw new ValidationException("course.instructorAbsent", firstAbsence);
    }

    private void validateNoOverlap(List<CourseDto> existing, CourseSchedule schedule, String errorKey)
            throws ValidationException {
        CourseDto conflicting = existing.stream()
                .filter(other -> other.schedule().overlaps(schedule))
                .findFirst()
                .orElse(null);
        if (conflicting != null)
            throw new ValidationException(errorKey, conflicting.name());
    }
}
