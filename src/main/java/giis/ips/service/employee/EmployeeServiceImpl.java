package giis.ips.service.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.service.workday.WorkdayValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    private final static Logger logger = LoggerFactory.getLogger(EmployeeServiceImpl.class);

    private final UserDao userDao;
    private final WorkdayDao workdayDao;
    private final WorkdayValidator workdayValidator;

    public EmployeeServiceImpl(UserDao userDao, WorkdayDao workdayDao, WorkdayValidator workdayValidator) {
        this.userDao = userDao;
        this.workdayDao = workdayDao;
        this.workdayValidator = workdayValidator;
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeDto getEmployee(long id) throws NotFoundException {
        logger.info("Fetching employee with ID: {}", id);

        EmployeeDto employee = userDao.getActiveEmployeeById(id)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        WorkdayDto workday = workdayDao.getActiveOn(id, LocalDate.now()).stream().findFirst().orElse(null);
        return employee.withWorkday(workday);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDto> getAllActiveEmployees() {
        logger.info("Fetching all active employees");
        List<EmployeeDto> employees = userDao.getAllActiveEmployees();

        List<Long> ids = employees.stream().map(EmployeeDto::id).toList();
        Map<Long, WorkdayDto> workdayByUser = workdayDao.getActiveOn(ids, LocalDate.now()).stream()
                .collect(Collectors.toMap(
                        WorkdayDto::userId, Function.identity(),
                        (first, second) -> first)
                );

        return employees.stream()
                .map(employee -> employee.withWorkday(workdayByUser.get(employee.id())))
                .toList();
    }

    @Override
    public long createEmployee(NewEmployeeDto newEmployee) throws ApplicationException {
        logger.info("Creating new employee with name: {} and surname: {}", newEmployee.name(), newEmployee.surname());

        validateNif(newEmployee.nif());
        WorkdayDto workday = toWorkdayDto(newEmployee);
        workdayValidator.validate(workday);

        if (userDao.existsByNif(newEmployee.nif()))
            throw new ValidationException("employee.duplicateNif");

        if (userDao.existsByEmail(newEmployee.email()))
            throw new ValidationException("employee.duplicateEmail");

        long userId = userDao.create(toNewUserDto(newEmployee));
        workdayDao.create(workday.withUserId(userId));

        return userId;
    }

    @Override
    public void deactivateEmployee(long employeeId) throws NotFoundException {
        logger.info("Deactivating employee with ID: {}", employeeId);

        userDao.getActiveEmployeeById(employeeId)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        userDao.deactivate(employeeId);
    }

    @Override
    @Transactional(rollbackFor = ApplicationException.class)
    public void update(long id, UpdateEmployeeDto employee) throws NotFoundException, ValidationException {
        logger.info("Updating employee with ID: {}", id);

        EmployeeDto employeeInDB = userDao.getActiveEmployeeById(id)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        if (!employee.email().equalsIgnoreCase(employeeInDB.email()) && userDao.existsByEmail(employee.email())) {
            throw new ValidationException("employee.duplicateEmail");
        }

        try {
            userDao.update(id, new UpdateUserDto(employee.name(), employee.surname(), employee.email()));
        } catch (DuplicateKeyException e) {
            throw new ValidationException("employee.duplicateEmail");
        }
    }

    private void validateNif(String nif) throws ValidationException {
        if (!nif.matches("\\d{8}[A-Z]"))
            throw new ValidationException("employee.invalidNif");
    }

    private NewUserDto toNewUserDto(NewEmployeeDto newEmployee) {
        return new NewUserDto(
                newEmployee.nif(),
                newEmployee.name(),
                newEmployee.surname(),
                newEmployee.email(),
                Role.EMPLOYEE,
                true
        );
    }

    private WorkdayDto toWorkdayDto(NewEmployeeDto newEmployee) {
        return new WorkdayDto(
                null,
                newEmployee.workdayType(),
                newEmployee.contractStartDate(),
                newEmployee.contractEndDate(),
                newEmployee.startTime(),
                newEmployee.activeDays(),
                null
        );
    }
}
