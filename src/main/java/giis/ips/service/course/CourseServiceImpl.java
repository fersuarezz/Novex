package giis.ips.service.course;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.Course;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.course.CourseSchedule;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.CreatedCourse;
import giis.ips.domain.model.course.EnrollmentCount;
import giis.ips.domain.model.course.NewCourseDto;
import giis.ips.domain.model.course.SeatAvailability;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.booking.BookingService;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.repair.RepairOrderDao;
import giis.ips.service.client.ClientDao;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.LongFunction;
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
    private final UserDao userDao;
    private final ClientDao clientDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceRequestDao;
    private final RepairOrderDao repairOrderDao;
    private final BookingService bookingService;
    private final RentalDao rentalDao;
    private final CourseValidator validator;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    public CreatedCourse createCourse(NewCourseDto course) throws ApplicationException {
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
        validateNotRented(facility, schedule);
        validateNoRepairOrder(course.facilityId(), schedule);

        long courseId = courseDao.insert(course);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.COURSE_CREATED, courseId, AuditDetails.of(
                "name", course.name(),
                "facility", facility.name(),
                "instructor", instructor.name() + " " + instructor.surname(),
                "startDate", course.startDate(),
                "endDate", course.endDate(),
                "startTime", course.startTime(),
                "durationMin", course.durationMin(),
                "days", course.days().stream().sorted().toList(),
                "capacity", course.capacity()));
        // El curso tiene prioridad sobre las reservas que coinciden con sus sesiones
        return new CreatedCourse(courseId, bookingService.cancelForCourse(courseId, course.facilityId(), schedule));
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

        List<Course> existing = courseDao.findByFacilityBetween(facilityId, schedule.startDate(), schedule.endDate());
        Map<Long, Set<LocalDate>> cancelled = cancelledSessionsOf(existing, schedule);
        List<Course> overlapping = overlapping(existing, schedule, cancelled);
        int available = facility.capacity();
        if (!overlapping.isEmpty()) {
            available = facility.type().allowsConcurrentCourses()
                    ? facility.capacity() - seatLoads(schedule, overlapping, cancelled).stream().mapToInt(SeatLoad::seats).max().orElse(0)
                    : 0;
        }
        return new SeatAvailability(facility.capacity(), Math.max(available, 0),
                overlapping.stream().map(Course::name).distinct().toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listCourses() {
        return toDtos(courseDao.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listCoursesByFacility(long facilityId) {
        return toDtos(courseDao.findByFacility(facilityId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseDto> listAvailableFor(long clientId) {
        LocalDate today = LocalDate.now(clock);
        Set<Long> subscribed = subscriptionDao.findCurrentByClient(clientId).stream()
                .map(CourseSubscriptionDto::courseId)
                .collect(Collectors.toSet());
        return toDtos(courseDao.findAll().stream()
                .filter(course -> !course.hasEnded(today) && !subscribed.contains(course.id()))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDto> listInstructors() {
        return employeeDao.getActiveInstructors();
    }

    @Override
    public SubscriptionStatus enroll(long courseId, long clientId) throws ApplicationException {
        logger.info("Client {} enrolling in course {}", clientId, courseId);

        Course course = lockCourse(courseId);
        requireActiveClient(clientId);
        if (course.hasEnded(LocalDate.now(clock)))
            throw new ValidationException("course.ended");
        if (subscriptionDao.findCurrent(courseId, clientId).isPresent())
            throw new ValidationException("course.alreadySubscribed");

        // Si hay alguien esperando no se salta la cola aunque quede una plaza libre
        EnrollmentCount enrollment = enrollmentOf(courseId);
        SubscriptionStatus status = enrollment.enrolled() < course.capacity() && enrollment.waiting() == 0
                ? SubscriptionStatus.ACTIVE
                : SubscriptionStatus.WAITLIST;
        long subscriptionId = subscriptionDao.insert(courseId, clientId, status);
        logger.info("Client {} enrolled in course {} with status {}", clientId, courseId, status);
        auditLog.record(AuditActor.user(clientId), AuditAction.COURSE_ENROLLED, courseId, AuditDetails.of(
                "course", course.name(),
                "subscriptionId", subscriptionId,
                "status", status));
        return status;
    }

    @Override
    public void unsubscribe(long courseId, long clientId) throws ApplicationException {
        logger.info("Client {} unsubscribing from course {}", clientId, courseId);

        Course course = lockCourse(courseId);
        CourseSubscriptionDto subscription = subscriptionDao.findCurrent(courseId, clientId)
                .orElseThrow(() -> new ValidationException("course.notSubscribed"));
        if (!subscriptionDao.cancel(subscription.id()))
            throw new ValidationException("course.notSubscribed");
        auditLog.record(AuditActor.user(clientId), AuditAction.COURSE_UNSUBSCRIBED, courseId, AuditDetails.of(
                "course", course.name(),
                "subscriptionId", subscription.id(),
                "previousStatus", subscription.status()));

        if (subscription.status() == SubscriptionStatus.ACTIVE)
            promoteNextWaiting(courseId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientCourseDto> listMine(long clientId) {
        List<CourseSubscriptionDto> subscriptions = subscriptionDao.findCurrentByClient(clientId);
        Map<Long, CourseDto> courses = toDtos(courseDao.findByIds(
                subscriptions.stream().map(CourseSubscriptionDto::courseId).toList())).stream()
                .collect(Collectors.toMap(CourseDto::id, course -> course));
        Map<Long, Integer> positions = subscriptionDao.waitlistPositions(clientId);

        return subscriptions.stream()
                .map(subscription -> toClientCourse(subscription, courses, positions))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public int countSessionsAffectedByRepair(long facilityId, LocalDateTime from, LocalDateTime to) {
        return countSessions(facilityId, from, to, schedule -> schedule.sessionDatesBetween(from, to));
    }

    @Override
    @Transactional(readOnly = true)
    public int countSessionsAffectedByExtension(long facilityId, LocalDateTime oldEnd, LocalDateTime newEnd) {
        return countSessions(facilityId, oldEnd, newEnd, schedule -> schedule.sessionDatesStartingBetween(oldEnd, newEnd));
    }

    private int countSessions(long facilityId, LocalDateTime from, LocalDateTime to,
                              Function<CourseSchedule, Stream<LocalDate>> sessions) {
        return courseDao.findByFacilityBetween(facilityId, from.toLocalDate(), to.toLocalDate()).stream()
                .mapToInt(course -> (int) sessions.apply(course.schedule()).count())
                .sum();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Set<LocalDate>> listCancelledSessions(long facilityId, LocalDate from, LocalDate to) {
        List<RepairOrderDto> orders = blockingOrders(facilityId, from, to);
        if (orders.isEmpty())
            return Map.of();
        return cancelledSessions(courseDao.findByFacilityBetween(facilityId, from, to), from, to, id -> orders);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Set<LocalDate>> listCancelledSessions(Collection<Course> courses, LocalDate from, LocalDate to) {
        Map<Long, List<RepairOrderDto>> ordersByFacility = new HashMap<>();
        return cancelledSessions(courses, from, to, facilityId -> ordersByFacility.computeIfAbsent(facilityId,
                id -> blockingOrders(id, from, to)));
    }

    private List<RepairOrderDto> blockingOrders(long facilityId, LocalDate from, LocalDate to) {
        return repairOrderDao.findBlockingBetween(facilityId, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    private static Map<Long, Set<LocalDate>> cancelledSessions(Collection<Course> courses, LocalDate from, LocalDate to,
                                                               LongFunction<List<RepairOrderDto>> ordersOf) {
        Map<Long, Set<LocalDate>> cancelled = new HashMap<>();
        for (Course course : courses) {
            Set<LocalDate> dates = course.schedule().cancelledBy(ordersOf.apply(course.facilityId())).stream()
                    .filter(date -> !date.isBefore(from) && !date.isAfter(to))
                    .collect(Collectors.toSet());
            if (!dates.isEmpty())
                cancelled.put(course.id(), dates);
        }
        return cancelled;
    }

    private static ClientCourseDto toClientCourse(CourseSubscriptionDto subscription, Map<Long, CourseDto> courses,
                                                  Map<Long, Integer> positions) {
        CourseDto course = courses.get(subscription.courseId());
        if (course == null)
            throw new IllegalStateException("Curso " + subscription.courseId() + " de la inscripción "
                    + subscription.id() + " no encontrado");
        Integer position = subscription.status() == SubscriptionStatus.WAITLIST
                ? positions.get(subscription.courseId())
                : null;
        return new ClientCourseDto(course, subscription.status(), position);
    }

    /**
     * Completa los cursos con los nombres de su instalación y su entrenador y con su ocupación, pidiendo cada
     * dato de una vez para todos los cursos.
     */
    private List<CourseDto> toDtos(List<Course> courses) {
        if (courses.isEmpty())
            return List.of();

        Map<Long, String> facilityNames = facilityDao.getAll().stream()
                .collect(Collectors.toMap(FacilityDto::id, FacilityDto::name));
        Set<Long> instructorIds = courses.stream()
                .map(Course::instructorId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> instructorNames = userDao.getByIds(instructorIds).stream()
                .collect(Collectors.toMap(UserDto::id, user -> user.name() + " " + user.surname()));
        Map<Long, EnrollmentCount> enrollments = subscriptionDao.countByCourses(
                courses.stream().map(Course::id).toList());

        return courses.stream()
                .map(course -> CourseDto.of(course,
                        facilityNames.get(course.facilityId()),
                        course.instructorId() == null ? null : instructorNames.get(course.instructorId()),
                        enrollments.getOrDefault(course.id(), EnrollmentCount.NONE)))
                .toList();
    }

    private EnrollmentCount enrollmentOf(long courseId) {
        return subscriptionDao.countByCourses(List.of(courseId)).getOrDefault(courseId, EnrollmentCount.NONE);
    }

    private void promoteNextWaiting(long courseId) {
        subscriptionDao.findFirstWaiting(courseId).ifPresent(next -> {
            if (!subscriptionDao.activate(next.id()))
                throw new IllegalStateException("No se pudo activar la inscripción " + next.id());
            logger.info("Client {} promoted from the waiting list of course {}", next.clientId(), courseId);
            auditLog.record(AuditActor.SYSTEM, AuditAction.COURSE_WAITLIST_PROMOTED, courseId, AuditDetails.of(
                    "subscriptionId", next.id(),
                    "clientId", next.clientId()));
        });
    }

    private Course lockCourse(long courseId) throws NotFoundException {
        return courseDao.findByIdForUpdate(courseId)
                .orElseThrow(() -> new NotFoundException("course.notFound"));
    }

    private void requireActiveClient(long clientId) throws NotFoundException {
        if (!clientDao.existsActive(clientId))
            throw new NotFoundException("user.notFound");
    }

    private void validateNoRepairOrder(long facilityId, CourseSchedule schedule) throws ValidationException {
        List<RepairOrderDto> orders = repairOrderDao.findBlockingBetween(facilityId,
                schedule.startDate().atStartOfDay(), schedule.endDate().plusDays(1).atStartOfDay());
        if (!schedule.cancelledBy(orders).isEmpty())
            throw new ValidationException("course.underRepair");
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
    private void validateFacilityShare(FacilityDto facility, NewCourseDto course, List<Course> existing)
            throws ValidationException {
        Map<Long, Set<LocalDate>> cancelled = cancelledSessionsOf(existing, course.schedule());
        List<Course> overlapping = overlapping(existing, course.schedule(), cancelled);
        if (overlapping.isEmpty())
            return;
        if (!facility.type().allowsConcurrentCourses())
            throw new ValidationException("course.facilityBusy", overlapping.get(0).name());

        for (SeatLoad load : seatLoads(course.schedule(), overlapping, cancelled)) {
            if (course.capacity() + load.seats() > facility.capacity())
                throw new ValidationException("course.facilityCapacityExceeded", load.date(), load.time(),
                        facility.capacity());
        }
    }

    /**
     * Ninguna sesión puede caer en un día en que la instalación está alquilada a una empresa.
     */
    private void validateNotRented(FacilityDto facility, CourseSchedule schedule) throws ValidationException {
        Optional<LocalDate> rented = rentalDao.findActiveDatesBetween(facility.id(), schedule.startDate(),
                        schedule.endDate()).stream()
                .filter(schedule::occursOn)
                .findFirst();
        if (rented.isPresent())
            throw new ValidationException("course.facilityRented", rented.get());
    }

    private Map<Long, Set<LocalDate>> cancelledSessionsOf(List<Course> courses, CourseSchedule schedule) {
        return listCancelledSessions(courses, schedule.startDate(), schedule.endDate());
    }

    private static boolean isCancelled(Map<Long, Set<LocalDate>> cancelled, Course course, LocalDate date) {
        return cancelled.getOrDefault(course.id(), Set.of()).contains(date);
    }

    private static List<Course> overlapping(List<Course> existing, CourseSchedule schedule,
                                            Map<Long, Set<LocalDate>> cancelled) {
        return existing.stream()
                .filter(other -> other.schedule().sharedDates(schedule)
                        .anyMatch(date -> !isCancelled(cancelled, other, date)))
                .toList();
    }

    /**
     * Plazas que ocupan los otros cursos en cada instante en que puede alcanzarse un máximo durante las sesiones
     * del horario. La ocupación solo sube cuando empieza una sesión, así que basta mirar esos instantes.
     */
    private static List<SeatLoad> seatLoads(CourseSchedule schedule, List<Course> overlapping,
                                            Map<Long, Set<LocalDate>> cancelled) {
        List<SeatLoad> loads = new ArrayList<>();
        for (LocalDate date : schedule.sessionDates().toList()) {
            List<Course> sameDay = overlapping.stream()
                    .filter(other -> other.schedule().occursOn(date) && !isCancelled(cancelled, other, date))
                    .toList();
            Stream.concat(Stream.of(schedule.startTime()),
                            sameDay.stream().map(other -> other.schedule().startTime()))
                    .filter(schedule::isRunningAt)
                    .forEach(time -> loads.add(new SeatLoad(date, time, sameDay.stream()
                            .filter(other -> other.schedule().isRunningAt(time))
                            .mapToInt(Course::capacity)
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

    private void validateNoOverlap(List<Course> existing, CourseSchedule schedule, String errorKey)
            throws ValidationException {
        Map<Long, Set<LocalDate>> cancelled = cancelledSessionsOf(existing, schedule);
        Course conflicting = overlapping(existing, schedule, cancelled).stream()
                .findFirst()
                .orElse(null);
        if (conflicting != null)
            throw new ValidationException(errorKey, conflicting.name());
    }
}
