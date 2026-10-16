package giis.ips.service.team;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.team.CoverageDto;
import giis.ips.domain.model.team.EmployeeScheduleDto;
import giis.ips.domain.model.team.NewTeamDto;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.team.TimeRangeDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import giis.ips.util.CoverageCalculator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private static final Logger logger = LoggerFactory.getLogger(TeamServiceImpl.class);

    static final int MIN_MEMBERS = 2;
    static final int MAX_NAME_LENGTH = 100;

    private final TeamDao teamDao;
    private final UserDao userDao;
    private final FacilityDao facilityDao;
    private final WorkdayDao workdayDao;
    private final CoverageCalculator coverageCalculator;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<TeamDto> listTeams() {
        logger.debug("Listing all teams");

        return teamDao.getAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeScheduleDto> listAvailableEmployees() {
        logger.debug("Listing available employee schedules");

        List<UserDto> employees = userDao.getActiveEmployeesWithoutTeam();
        Map<Long, List<WorkdayDto>> workdaysByUser = activeWorkdays(employees.stream().map(UserDto::id).toList())
                .stream()
                .collect(Collectors.groupingBy(WorkdayDto::userId));
        return employees.stream()
                .map(e -> new EmployeeScheduleDto(e, workdaysByUser.getOrDefault(e.id(), List.of())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacilityDto> listAvailableFacilities() {
        logger.debug("Listing availability facilities");

        return facilityDao.getAvailableFacilities();
    }

    @Override
    public List<DayOfWeek> openingDays() {
        logger.debug("Listing opening days for facilities");

        return coverageCalculator.openingDays();
    }

    @Override
    public TimeRangeDto openingHours() {
        logger.debug("Listing opening hours for facilities");

        return coverageCalculator.openingHours();
    }

    @Override
    public CoverageDto calculateCoverage(List<Long> employeeIds) {
        logger.debug("Calculating coverage for facilities");

        return coverageCalculator.calculate(activeWorkdays(distinct(employeeIds)));
    }

    @Override
    @Transactional(rollbackFor = ValidationException.class)
    public long createTeam(NewTeamDto team) throws ValidationException {
        logger.debug("Creating team " + team.name());

        List<Long> employeeIds = distinct(team.employeeIds());
        List<Long> facilityIds = distinct(team.facilityIds());

        validateName(team.name());
        validateEmployees(employeeIds);
        validateFacilities(facilityIds);
        if (!calculateCoverage(employeeIds).fullyCovered()) {
            throw new ValidationException("team.notCovered");
        }

        long teamId;
        try {
            teamId = teamDao.create(team.name());
        } catch (DuplicateKeyException e) {
            throw new ValidationException("team.nameDuplicated", team.name());
        }
        teamDao.assignMembers(teamId, employeeIds);
        teamDao.assignFacilities(teamId, facilityIds);
        return teamId;
    }

    private void validateName(String name) throws ValidationException {
        if (name.isBlank()) {
            throw new ValidationException("team.nameRequired");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("team.nameTooLong", MAX_NAME_LENGTH);
        }
        if (teamDao.existsByName(name)) {
            throw new ValidationException("team.nameDuplicated", name);
        }
    }

    private void validateEmployees(List<Long> employeeIds) throws ValidationException {
        if (employeeIds.size() < MIN_MEMBERS) {
            throw new ValidationException("team.minMembers", MIN_MEMBERS);
        }
        Set<Long> available = userDao.getActiveEmployeesWithoutTeam().stream()
                .map(UserDto::id)
                .collect(Collectors.toSet());
        if (!available.containsAll(employeeIds)) {
            throw new ValidationException("team.employeeNotAvailable");
        }
    }

    private void validateFacilities(List<Long> facilityIds) throws ValidationException {
        if (facilityIds.isEmpty()) {
            throw new ValidationException("team.minFacilities");
        }
        Set<Long> available = facilityDao.getAvailableFacilities().stream()
                .map(FacilityDto::id)
                .collect(Collectors.toSet());
        if (!available.containsAll(facilityIds)) {
            throw new ValidationException("team.facilityNotAvailable");
        }
    }

    private List<WorkdayDto> activeWorkdays(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        return workdayDao.getActiveOn(userIds, LocalDate.now(clock));
    }

    private static List<Long> distinct(List<Long> ids) {
        return List.copyOf(new LinkedHashSet<>(ids));
    }
}
