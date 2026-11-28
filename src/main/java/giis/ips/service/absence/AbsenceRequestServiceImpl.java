package giis.ips.service.absence;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.audit.AuditLog;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.absence.*;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.course.Course;
import giis.ips.service.course.CourseDao;
import giis.ips.service.course.CourseService;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.util.CoverageCalculator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional
public class AbsenceRequestServiceImpl implements AbsenceRequestService{

    private final static Logger logger = LoggerFactory.getLogger(AbsenceRequestServiceImpl.class);

    private final EmployeeDao employeeDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceRequestDao;
    private final CourseDao courseDao;
    private final CourseService courseService;
    private final CoverageCalculator coverageCalculator;
    private final Clock clock;
    private final AuditLog auditLog;

    /**
     * Registra una solicitud de ausencia, pendiente o denegada según se cumplan las condiciones.
     *
     * @param dto datos de la solicitud
     * @return identificador, estado y motivo de denegación de la solicitud
     * @throws ApplicationException si los datos de la solicitud no son válidos
     */
    @Override
    public AbsenceRequestResult createAbsenceRequest(NewAbsenceRequestDto dto) throws ApplicationException {
        logger.info("Creating new absence request with employee id {}, start date {} and end date {}",
                dto.userId(),
                dto.startDate(),dto.endDate());

        validateDates(dto);
        EmployeeDto employee = getEmployee(dto.userId());

        List<WorkdayDto> workdays = getWorkdays(dto.userId(), dto.startDate(), dto.endDate());
        validateContract(workdays, dto.startDate(), dto.endDate());
        int days = countWorkingDays(workdays, dto.startDate(), dto.endDate());

        String denial = findDenialReason(dto, employee, workdays, days);
        AbsenceStatus status = denial == null ? AbsenceStatus.PENDING : AbsenceStatus.REJECTED;
        long id = absenceRequestDao.insert(dto, days, status, denial);
        auditLog.record(AuditActor.user(dto.userId()), AuditAction.ABSENCE_REQUESTED, id, AuditDetails.of(
                "type", dto.type(),
                "startDate", dto.startDate(),
                "endDate", dto.endDate(),
                "days", days,
                "status", status,
                "denialReason", denial));
        return new AbsenceRequestResult(id, status, denial);
    }

    @Override
    public List<AbsenceRequestDto> listMine(long userId) {
        return absenceRequestDao.findByRequester(userId);
    }

    @Override
    public List<AbsenceBalanceDto> balances(long userId, AbsencePeriod period) {
        return Arrays.stream(AbsenceType.values())
                .map(type -> new AbsenceBalanceDto(type, absenceRequestDao.usedDays(userId, type, period)))
                .toList();
    }


    @Override
    public void cancel(long requestId, long userId) throws ApplicationException {
        if (!absenceRequestDao.cancel(requestId, userId))
            throw new ApplicationException("absencerequest.cannotCancel");
        auditLog.record(AuditActor.user(userId), AuditAction.ABSENCE_CANCELLED, requestId, AuditDetails.NONE);
    }

    @Override
    public List<PendingAbsenceDto> listPending() {
        return absenceRequestDao.findPending();
    }

    /**
     * Aprueba una solicitud pendiente si no coincide con cursos que imparta el solicitante, su equipo sigue quedando cubierto y deniega automáticamente
     * las solicitudes pendientes de sus compañeros que dejen de estarlo.
     *
     * @param requestId solicitud a aprobar
     * @param adminId   administrador que la aprueba
     * @param reason    motivo de la aprobación
     * @throws ApplicationException si no hay motivo, la solicitud no está pendiente, el solicitante imparte un curso en
     *                              esas fechas o no queda cubierta
     */
    @Override
    public void approve(long requestId, long adminId, String reason) throws ApplicationException {
        AbsenceRequestDto request = getPending(requestId);

        if (teachesBetween(request.userId(), request.startDate(), request.endDate()))
            throw new ApplicationException("absencerequest.instructorHasCourse");
        if (!isCovered(request))
            throw new ApplicationException("absencerequest.noCoverage");

        resolve(requestId, AbsenceStatus.APPROVED, reason, adminId);
        auditLog.record(AuditActor.user(adminId), AuditAction.ABSENCE_APPROVED, requestId,
                resolutionDetails(request, reason));
        rejectUncoveredTeammates(request);
    }

    @Override
    public void reject(long requestId, long adminId, String reason) throws ApplicationException {
        requireReason(reason);
        AbsenceRequestDto request = getPending(requestId);
        resolve(requestId, AbsenceStatus.REJECTED, reason, adminId);
        auditLog.record(AuditActor.user(adminId), AuditAction.ABSENCE_REJECTED, requestId,
                resolutionDetails(request, reason));
    }

    private static AuditDetails resolutionDetails(AbsenceRequestDto request, String reason) {
        return AuditDetails.of(
                "requesterId", request.userId(),
                "type", request.type(),
                "startDate", request.startDate(),
                "endDate", request.endDate(),
                "reason", reason);
    }


    private AbsenceRequestDto getPending(long requestId) throws ApplicationException {
        AbsenceRequestDto request = absenceRequestDao.findById(requestId)
                .filter(r -> r.status() == AbsenceStatus.PENDING)
                .orElseThrow(() -> new ApplicationException("absencerequest.notFound"));
        if (employeeDao.getActiveById(request.userId()).isEmpty())
            throw new ApplicationException("absencerequest.notFound");
        return request;
    }

    private void requireReason(String reason) throws ApplicationException {
        if (reason == null || reason.isBlank())
            throw new ApplicationException("absencerequest.reasonRequired");
    }

    private void resolve(long requestId, AbsenceStatus status, String reason, long adminId)
            throws ApplicationException {
        if (!absenceRequestDao.resolve(requestId, status, reason, adminId))
            throw new ApplicationException("absencerequest.notFound");
    }

    /**
     * Deniega automáticamente las solicitudes pendientes de los compañeros que se solapan con la
     * aprobada y que, tras aprobarla, ya no quedan cubiertas.
     *
     * @param approved solicitud recién aprobada
     * @throws ApplicationException si el solicitante de la solicitud aprobada ya no existe
     */
    private void rejectUncoveredTeammates(AbsenceRequestDto approved) throws ApplicationException {
        EmployeeDto employee = getEmployee(approved.userId());
        if (employee.teamId() == null) return;

        List<Long> teammateIds = employeeDao.findActiveTeammateIds(employee.teamId(), employee.id());
        List<AbsenceRequestDto> affected = absenceRequestDao.findOverlapping(
                teammateIds, AbsenceStatus.PENDING, approved.startDate(), approved.endDate());

        for (AbsenceRequestDto pending : affected) {
            if (!isCovered(pending)) {
                absenceRequestDao.resolve(pending.id(), AbsenceStatus.REJECTED, "absencerequest.noCoverage", null);
                auditLog.record(AuditActor.SYSTEM, AuditAction.ABSENCE_AUTO_REJECTED, pending.id(), AuditDetails.of(
                        "requesterId", pending.userId(),
                        "startDate", pending.startDate(),
                        "endDate", pending.endDate(),
                        "reason", "absencerequest.noCoverage",
                        "approvedRequestId", approved.id()));
            }
        }
    }

    /**
     * Indica si el empleado imparte alguna sesión de un curso entre las dos fechas (ambas incluidas).
     */
    private boolean teachesBetween(long userId, LocalDate start, LocalDate end) {
        List<Course> courses = courseDao.findByInstructorBetween(userId, start, end);
        Map<Long, Set<LocalDate>> cancelled = courseService.listCancelledSessions(courses, start, end);
        return courses.stream().anyMatch(course -> course.schedule().sessionDates()
                .anyMatch(date -> !date.isBefore(start) && !date.isAfter(end)
                        && !cancelled.getOrDefault(course.id(), Set.of()).contains(date)));
    }

    private boolean isCovered(AbsenceRequestDto request) throws ApplicationException {
        EmployeeDto employee = getEmployee(request.userId());
        List<WorkdayDto> workdays = getWorkdays(request.userId(), request.startDate(), request.endDate());
        return hasTeamCoverage(employee, workdays, request.startDate(), request.endDate());
    }


    private EmployeeDto getEmployee(long userId) throws ApplicationException {
        return employeeDao.getActiveById(userId)
                .orElseThrow(() -> new ApplicationException("employee.notFound"));
    }

    private List<WorkdayDto> getWorkdays(long userId, LocalDate start, LocalDate end) {
        return workdayDao.getActiveBetween(List.of(userId), start, end);
    }


    private void validateDates(NewAbsenceRequestDto dto) throws ApplicationException {
        if (dto.startDate().isBefore(LocalDate.now(clock)))
            throw new ApplicationException("absencerequest.pastDate");

        if (dto.endDate().isBefore(dto.startDate()))
            throw new ApplicationException("absencerequest.invalidDates");

        AbsencePeriod current = AbsencePeriod.containing(LocalDate.now(clock));
        if (!current.contains(dto.startDate()) || !current.contains(dto.endDate()))
            throw new ApplicationException("absencerequest.outsideCurrentPeriod");
    }

    /**
     * Comprueba que el solicitante tenga contrato durante todo el periodo.
     *
     * @param workdays jornadas del solicitante en el periodo
     * @param start    primer día de la ausencia
     * @param end      último día de la ausencia
     * @throws ApplicationException si no tiene jornada o algún día queda fuera de contrato
     */
    private void validateContract(List<WorkdayDto> workdays, LocalDate start, LocalDate end) throws ApplicationException {
        if (workdays.isEmpty())
            throw new ApplicationException("absencerequest.noWorkday");

        boolean coveredByContract = daysBetween(start, end)
                .allMatch(day -> workdays.stream().anyMatch(w -> inContract(w, day)));
        if (!coveredByContract)
            throw new ApplicationException("absencerequest.outsideContract");
    }

    private int countWorkingDays(List<WorkdayDto> workdays, LocalDate start, LocalDate end) throws ApplicationException {
        int days = (int) daysBetween(start, end)
                .filter(day -> worksOnAny(workdays, day))
                .count();
        if (days == 0)
            throw new ApplicationException("absencerequest.noWorkingDays");
        return days;
    }


    /**
     * Comprueba solapamiento, saldo y cobertura del equipo, y devuelve el primer motivo de denegación.
     *
     * @param dto      datos de la solicitud
     * @param employee empleado que la solicita
     * @param workdays jornadas del solicitante
     * @param days     días laborables solicitados
     * @return clave del motivo de denegación, o {@code null} si se cumplen todas las condiciones
     */
    private String findDenialReason(NewAbsenceRequestDto dto, EmployeeDto employee,
                                    List<WorkdayDto> workdays, int days) {
        if (absenceRequestDao.existsOverlap(dto.userId(), dto.startDate(), dto.endDate()))
            return "absencerequest.existsOverlap";
        if (!hasEnoughBalance(dto, days))
            return "absencerequest.insufficientBalance";
        if (teachesBetween(dto.userId(), dto.startDate(), dto.endDate()))
            return "absencerequest.instructorHasCourse";
        if (!hasTeamCoverage(employee, workdays, dto.startDate(), dto.endDate()))
            return "absencerequest.noCoverage";
        return null;
    }

    private boolean hasEnoughBalance(NewAbsenceRequestDto dto, int days) {
        AbsencePeriod period = AbsencePeriod.containing(dto.startDate());
        int used = absenceRequestDao.usedDays(dto.userId(), dto.type(), period);
        return used + days <= dto.type().getMaxDays();
    }



    /**
     * Indica si los compañeros de equipo cubren el turno del solicitante todos los días del periodo.
     *
     * @param requester         empleado que solicita la ausencia
     * @param requesterWorkdays jornadas del solicitante
     * @param start             primer día de la ausencia
     * @param end               último día de la ausencia
     * @return {@code true} si todos los días quedan cubiertos
     */
    private boolean hasTeamCoverage(EmployeeDto requester, List<WorkdayDto> requesterWorkdays,
                                    LocalDate start, LocalDate end) {
        if (requester.teamId() == null) return true;

        List<Long> teammateIds = employeeDao.findActiveTeammateIds(requester.teamId(), requester.id());
        if (teammateIds.isEmpty()) return false;

        List<AbsenceRequestDto> absences = absenceRequestDao.findOverlapping(
                teammateIds, AbsenceStatus.APPROVED, start, end);
        List<WorkdayDto> teammateWorkdays = workdayDao.getActiveBetween(teammateIds, start, end);

        return daysBetween(start, end)
                .allMatch(day -> isDayCovered(day, requesterWorkdays, teammateWorkdays, absences));
    }

    /**
     * Indica si los compañeros disponibles un día cubren todas las horas del turno del solicitante.
     *
     * @param day               día a comprobar
     * @param requesterWorkdays jornadas del solicitante
     * @param teammateWorkdays  jornadas de los compañeros
     * @param absences          ausencias aprobadas de los compañeros
     * @return {@code true} si el día queda cubierto
     */
    private boolean isDayCovered(LocalDate day, List<WorkdayDto> requesterWorkdays,
                                 List<WorkdayDto> teammateWorkdays, List<AbsenceRequestDto> absences) {
        Optional<WorkdayDto> shift = findWorkdayOn(requesterWorkdays, day);
        if (shift.isEmpty()) return true;

        List<WorkdayDto> available = availableOn(day, teammateWorkdays, absences);
        return coverageCalculator.isShiftCovered(shift.get(), available, day.getDayOfWeek());
    }

    private List<WorkdayDto> availableOn(LocalDate day, List<WorkdayDto> workdays, List<AbsenceRequestDto> absences) {
        return workdays.stream()
                .filter(w -> worksOn(w, day))
                .filter(w -> !isAbsentOn(w.userId(), day, absences))
                .toList();
    }


    private Stream<LocalDate> daysBetween(LocalDate start, LocalDate end) {
        return start.datesUntil(end.plusDays(1));
    }

    private Optional<WorkdayDto> findWorkdayOn(List<WorkdayDto> workdays, LocalDate day) {
        return workdays.stream().filter(w -> worksOn(w, day)).findFirst();
    }

    private boolean inContract(WorkdayDto w, LocalDate day) {
        return !day.isBefore(w.contractStartDate()) && !day.isAfter(w.contractEndDate());
    }

    private boolean worksOnAny(List<WorkdayDto> workdays, LocalDate day) {
        return findWorkdayOn(workdays, day).isPresent();
    }

    private boolean worksOn(WorkdayDto workday, LocalDate day) {
        return inContract(workday, day) && workday.activeDays().contains(day.getDayOfWeek());
    }

    private boolean isAbsentOn(long userId, LocalDate day, List<AbsenceRequestDto> absences) {
        return absences.stream().anyMatch(a ->
                a.userId() == userId
                        && !day.isBefore(a.startDate())
                        && !day.isAfter(a.endDate()));
    }
}
