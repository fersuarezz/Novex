package giis.ips.service.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.security.PasswordGenerator;
import giis.ips.security.PasswordHasher;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.team.TeamService;
import giis.ips.service.ticket.TicketService;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.service.workday.WorkdayService;
import giis.ips.service.workday.WorkdayValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    static final int MIN_PASSWORD_LENGTH = 8;

    private final static Logger logger = LoggerFactory.getLogger(EmployeeServiceImpl.class);

    private final UserDao userDao;
    private final EmployeeDao employeeDao;
    private final WorkdayDao workdayDao;
    private final WorkdayValidator workdayValidator;
    private final WorkdayService workdayService;
    private final TeamService teamService;
    private final TicketService ticketService;
    private final AuditLog auditLog;
    private final PasswordHasher passwordHasher;
    private final PasswordGenerator passwordGenerator;

    public EmployeeServiceImpl(UserDao userDao, EmployeeDao employeeDao, WorkdayDao workdayDao, WorkdayValidator workdayValidator,
                               WorkdayService workdayService, TeamService teamService,
                               TicketService ticketService, AuditLog auditLog, PasswordHasher passwordHasher,
                               PasswordGenerator passwordGenerator) {
        this.userDao = userDao;
        this.employeeDao = employeeDao;
        this.workdayDao = workdayDao;
        this.workdayValidator = workdayValidator;
        this.workdayService = workdayService;
        this.teamService = teamService;
        this.ticketService = ticketService;
        this.auditLog = auditLog;
        this.passwordHasher = passwordHasher;
        this.passwordGenerator = passwordGenerator;
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeDto getEmployee(long id) throws NotFoundException {
        logger.info("Fetching employee with ID: {}", id);

        EmployeeDto employee = employeeDao.getActiveById(id)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        List<WorkdayDto> workdays = workdayDao.getAllByUsers(List.of(id));
        return withWorkdays(employee, workdays, LocalDate.now());
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDto> getAllActiveEmployees() {
        logger.info("Fetching all active employees");
        List<EmployeeDto> employees = employeeDao.getAllActive();

        List<Long> ids = employees.stream().map(EmployeeDto::id).toList();
        Map<Long, List<WorkdayDto>> workdaysByUser = workdayDao.getAllByUsers(ids).stream()
                .collect(Collectors.groupingBy(WorkdayDto::userId));

        LocalDate today = LocalDate.now();
        return employees.stream()
                .map(employee -> withWorkdays(employee, workdaysByUser.getOrDefault(employee.id(), List.of()), today))
                .toList();
    }

    private EmployeeDto withWorkdays(EmployeeDto employee, List<WorkdayDto> workdays, LocalDate today) {
        WorkdayDto current = workdays.stream().filter(w -> w.isActiveOn(today)).findFirst().orElse(null);
        return employee.withWorkdays(current, workdays);
    }

    @Override
    public long createEmployee(NewEmployeeDto newEmployee) throws ApplicationException {
        logger.info("Creating new employee with name: {} and surname: {}", newEmployee.name(), newEmployee.surname());

        validateNif(newEmployee.nif());
        validatePassword(newEmployee.password());
        WorkdayDto workday = newEmployee.toWorkday();
        workdayValidator.validate(workday);

        if (userDao.existsByNif(newEmployee.nif()))
            throw new ValidationException("employee.duplicateNif");

        if (userDao.existsByEmail(newEmployee.email()))
            throw new ValidationException("employee.duplicateEmail");

        long userId;
        try {
            userId = userDao.create(newEmployee.toUser());
        } catch (DuplicateNifException e) {
            throw new ValidationException("employee.duplicateNif");
        } catch (DuplicateEmailException e) {
            throw new ValidationException("employee.duplicateEmail");
        }
        employeeDao.insert(userId, newEmployee.instructor());
        if (newEmployee.password() != null)
            userDao.setPassword(userId, passwordHasher.hash(newEmployee.password()));
        workdayDao.create(workday.withUserId(userId));
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_CREATED, userId, AuditDetails.of(
                "name", newEmployee.name() + " " + newEmployee.surname(),
                "nif", newEmployee.nif(),
                "email", newEmployee.email(),
                "instructor", newEmployee.instructor(),
                "canSignIn", newEmployee.password() != null)
                .with("workday", describe(workday)));

        return userId;
    }

    @Override
    @Transactional(rollbackFor = ApplicationException.class)
    public void deactivateEmployee(long employeeId) throws NotFoundException, ValidationException {
        logger.info("Deactivating employee with ID: {}", employeeId);

        EmployeeDto employee = employeeDao.getActiveById(employeeId)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        if (employee.teamId() != null)
            teamService.checkCoverageWithout(employee.teamId(), employeeId);

        userDao.deactivate(employeeId);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_DEACTIVATED, employeeId, AuditDetails.of(
                "name", employee.name() + " " + employee.surname(),
                "teamId", employee.teamId()));
        ticketService.reassignOpenTicketsOf(employeeId);
    }

    @Override
    public String resetPassword(long employeeId) throws NotFoundException {
        EmployeeDto employee = employeeDao.getActiveById(employeeId)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));
        logger.info("Resetting the password of employee with ID: {}", employeeId);

        String password = passwordGenerator.generate();
        userDao.setPassword(employeeId, passwordHasher.hash(password));
        // Ni la contraseña ni nada con lo que se pueda adivinar: el registro no se puede borrar
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_PASSWORD_RESET, employeeId, AuditDetails.of(
                "name", employee.name() + " " + employee.surname()));
        return password;
    }

    @Override
    @Transactional(rollbackFor = ApplicationException.class)
    public void update(long id, UpdateEmployeeDto employee) throws NotFoundException, ValidationException {
        logger.info("Updating employee with ID: {}", id);

        validateNif(employee.nif());
        EmployeeDto employeeInDB = employeeDao.getActiveById(id)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        if (!employee.nif().equals(employeeInDB.nif()) && userDao.existsByNif(employee.nif()))
            throw new ValidationException("employee.duplicateNif");

        if (!employee.email().equalsIgnoreCase(employeeInDB.email()) && userDao.existsByEmail(employee.email()))
            throw new ValidationException("employee.duplicateEmail");

        WorkdayDto workday = employee.toWorkday();
        workdayValidator.validate(workday);
        boolean workdayChanges = workdayService.isChange(id, workday);
        if (employeeInDB.teamId() != null && workdayChanges)
            teamService.checkCoverageReplacing(employeeInDB.teamId(), id, workday);

        workdayService.save(id, workday, employee.confirmOverwrite());

        try {
            userDao.update(id, employee.toUser());
        } catch (DuplicateNifException e) {
            throw new ValidationException("employee.duplicateNif");
        } catch (DuplicateEmailException e) {
            throw new ValidationException("employee.duplicateEmail");
        }
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.EMPLOYEE_UPDATED, id,
                changes(employeeInDB, employee, workdayChanges ? workday : null));
    }

    /** Solo lo que cambia, con su valor anterior y el nuevo. */
    private static AuditDetails changes(EmployeeDto before, UpdateEmployeeDto after, WorkdayDto newWorkday) {
        List<String> changed = new ArrayList<>();
        AuditDetails details = AuditDetails.of("name", before.name() + " " + before.surname());
        if (!before.nif().equals(after.nif())) {
            changed.add("nif");
            details = details.with("previousNif", before.nif()).with("nif", after.nif());
        }
        if (!before.name().equals(after.name()) || !before.surname().equals(after.surname())) {
            changed.add("name");
            details = details.with("newName", after.name() + " " + after.surname());
        }
        if (!before.email().equalsIgnoreCase(after.email())) {
            changed.add("email");
            details = details.with("previousEmail", before.email()).with("email", after.email());
        }
        if (newWorkday != null) {
            changed.add("workday");
            details = details.with("previousWorkday", before.currentWorkday() == null ? null : describe(before.currentWorkday()))
                    .with("workday", describe(newWorkday));
        }
        return details.with("changedFields", changed);
    }

    /** La jornada en una línea: tipo, contrato, hora de entrada y días. */
    private static String describe(WorkdayDto workday) {
        return workday.type() + " " + workday.contractStartDate() + "/" + workday.contractEndDate()
                + " " + workday.startHour() + " " + workday.activeDays().stream().sorted()
                .map(day -> day.name().substring(0, 3)).toList();
    }

    @Override
    public void deleteWorkday(long employeeId, long workdayId) throws NotFoundException, ValidationException {
        logger.info("Deleting workday {} of employee {}", workdayId, employeeId);

        EmployeeDto employee = employeeDao.getActiveById(employeeId)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        WorkdayDto workday = workdayDao.getAllByUsers(List.of(employeeId)).stream()
                .filter(w -> w.id() == workdayId)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("workday.notFound"));

        if (!workday.contractStartDate().isAfter(LocalDate.now()))
            throw new ValidationException("workday.onlyFutureDeletable");

        if (employee.teamId() != null)
            teamService.checkCoverageWithoutWorkday(employee.teamId(), employeeId, workdayId);

        if (!workdayDao.delete(workdayId))
            throw new NotFoundException("workday.notFound");
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.WORKDAY_DELETED, workdayId, AuditDetails.of(
                "employee", employee.name() + " " + employee.surname(),
                "employeeId", employeeId,
                "workday", describe(workday)));
    }

    private void validatePassword(String password) throws ValidationException {
        if (password != null && password.length() < MIN_PASSWORD_LENGTH)
            throw new ValidationException("employee.passwordTooShort", MIN_PASSWORD_LENGTH);
    }

    private void validateNif(String nif) throws ValidationException {
        if (!nif.matches("\\d{8}[A-Z]"))
            throw new ValidationException("employee.invalidNif");
    }
}
