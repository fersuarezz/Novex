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
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class CourseServiceImpl implements CourseService {

    private final static Logger logger = LoggerFactory.getLogger(CourseServiceImpl.class);

    private final CourseDao courseDao;
    private final CourseSubscriptionDao subscriptionDao;
    private final FacilityDao facilityDao;
    private final UserDao userDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceRequestDao;
    private final CourseValidator validator;
    private final Clock clock;

    @Override
    public long createCourse(NewCourseDto course) throws ApplicationException {
        logger.info("Creating course '{}' in facility {} with instructor {}",
                course.name(), course.facilityId(), course.instructorId());

        validator.validate(course);
        validateFacility(course);
        EmployeeDto instructor = userDao.getActiveInstructorById(course.instructorId())
                .orElseThrow(() -> new ValidationException("course.instructorNotFound"));

        CourseSchedule schedule = course.schedule();
        validateInstructorWorks(instructor, schedule);
        validateInstructorNotAbsent(instructor, schedule);
        validateNoOverlap(courseDao.findByInstructorBetween(instructor.id(), schedule.startDate(), schedule.endDate()),
                schedule, "course.instructorBusy");
        validateNoOverlap(courseDao.findByFacilityBetween(course.facilityId(), schedule.startDate(), schedule.endDate()),
                schedule, "course.facilityBusy");

        return courseDao.insert(course);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listCourses() {
        return courseDao.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listOpenCourses() {
        LocalDate today = LocalDate.now(clock);
        return courseDao.findAll().stream()
                .filter(course -> !course.hasEnded(today))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDto> listInstructors() {
        return userDao.getActiveInstructors();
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
        boolean isActiveClient = userDao.getById(clientId)
                .filter(user -> user.role() == Role.CLIENT && user.active())
                .isPresent();
        if (!isActiveClient)
            throw new NotFoundException("user.notFound");
    }

    private void validateFacility(NewCourseDto course) throws ValidationException {
        FacilityDto facility = facilityDao.getById(course.facilityId())
                .orElseThrow(() -> new ValidationException("course.facilityNotFound"));
        if (course.capacity() > facility.capacity())
            throw new ValidationException("course.capacityExceedsFacility", facility.capacity());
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
