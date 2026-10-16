package giis.ips.service.employee;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    private final static Logger logger = LoggerFactory.getLogger(EmployeeServiceImpl.class);

    private final static List<Set<DayOfWeek>> VALID_DAYS = List.of(
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
            EnumSet.range(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY)
    );

    private final UserDao userDao;
    private final WorkdayDao workdayDao;
    private final ClubHours clubHours;

    public EmployeeServiceImpl(UserDao userDao, ClubHours clubHours, WorkdayDao workdayDao) {
        this.userDao = userDao;
        this.clubHours = clubHours;
        this.workdayDao = workdayDao;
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

        checkEmployeeData(newEmployee);

        if (userDao.existsByNif(newEmployee.nif()))
            throw new ApplicationException("employee.duplicateNif");

        if (userDao.existsByEmail(newEmployee.email()))
            throw new ApplicationException("employee.duplicateEmail");

        long userId = userDao.create(toNewUserDto(newEmployee));

        WorkdayDto workdayDto = createWorkdayDto(newEmployee, userId);
        workdayDao.create(workdayDto);

        return userId;
    }

    @Override
    public void deactivateEmployee(long employeeId) throws NotFoundException {
        logger.info("Deactivating employee with ID: {}", employeeId);

        UserDto user = userDao.getById(employeeId)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));
        if (user.role() != Role.EMPLOYEE || !user.active())
            throw new NotFoundException("employee.notFound");

        userDao.deactivate(employeeId);
    }

    private void checkEmployeeData(NewEmployeeDto newEmployee) throws ApplicationException {
        if (!newEmployee.nif().matches("\\d{8}[A-Z]"))
            throw new ApplicationException("employee.invalidNif");

        if (!VALID_DAYS.contains(newEmployee.activeDays()))
            throw new ApplicationException("employee.invalidActiveDaysPeriod");

        if (newEmployee.startTime().getMinute() != 0 || newEmployee.startTime().getSecond() != 0)
            throw new ApplicationException("employee.invalidStartTimeMinutes");

        if (newEmployee.startTime().isBefore(clubHours.opening()))
            throw new ApplicationException("employee.invalidStartTime");

        LocalTime end = newEmployee.startTime().plusHours(newEmployee.workdayType().getDailyHours());
        if (end.isBefore(newEmployee.startTime()) || end.isAfter(clubHours.closing()))
            throw new ApplicationException("employee.invalidEndTime");

        if (newEmployee.contractEndDate().isBefore(newEmployee.contractStartDate()))
            throw new ApplicationException("employee.invalidContractEndDate");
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

    private WorkdayDto createWorkdayDto(NewEmployeeDto newEmployee, long userId) {
        return new WorkdayDto(
                null,
                newEmployee.workdayType(),
                newEmployee.contractStartDate(),
                newEmployee.contractEndDate(),
                newEmployee.startTime(),
                newEmployee.activeDays(),
                userId
        );
    }
}
