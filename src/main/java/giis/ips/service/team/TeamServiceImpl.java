package giis.ips.service.team;

import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.service.audit.AuditLog;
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
import giis.ips.service.employee.EmployeeDao;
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
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private static final Logger logger = LoggerFactory.getLogger(TeamServiceImpl.class);

    static final int MIN_MEMBERS = 2;
    static final int MAX_NAME_LENGTH = 100;

    private static final int COVERAGE_WINDOW_DAYS = 90;

    private final TeamDao teamDao;
    private final EmployeeDao employeeDao;
    private final FacilityDao facilityDao;
    private final WorkdayDao workdayDao;
    private final CoverageCalculator coverageCalculator;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    @Transactional(readOnly = true)
    public List<TeamDto> listTeams() {
        logger.info("Listing all teams");

        return teamDao.getAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeScheduleDto> listAvailableEmployees() {
        logger.info("Listing available employee schedules");

        List<UserDto> employees = employeeDao.getActiveWithoutTeam();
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
        logger.info("Listing availability facilities");

        return facilityDao.getAvailableFacilities();
    }

    @Override
    public List<DayOfWeek> openingDays() {
        logger.info("Listing opening days for facilities");

        return coverageCalculator.openingDays();
    }

    @Override
    public TimeRangeDto openingHours() {
        logger.info("Listing opening hours for facilities");

        return coverageCalculator.openingHours();
    }

    @Override
    public CoverageDto calculateCoverage(List<Long> employeeIds) {
        logger.info("Calculating coverage for facilities");

        return coverageCalculator.calculate(activeWorkdays(distinct(employeeIds)));
    }

    @Override
    @Transactional(rollbackFor = ValidationException.class)
    public long createTeam(NewTeamDto team) throws ValidationException {
        logger.info("Creating team {}", team.name());

        List<Long> employeeIds = distinct(team.employeeIds());
        List<Long> facilityIds = distinct(team.facilityIds());

        validateName(team.name());
        validateEmployees(employeeIds);
        validateFacilities(facilityIds);
        checkCoverageOfNewTeam(employeeIds);

        long teamId;
        try {
            teamId = teamDao.create(team.name());
        } catch (DuplicateKeyException e) {
            throw new ValidationException("team.nameDuplicated", team.name());
        }
        teamDao.assignMembers(teamId, employeeIds);
        teamDao.assignFacilities(teamId, facilityIds);
        auditLog.record(AuditActor.CURRENT_USER, AuditAction.TEAM_CREATED, teamId, AuditDetails.of(
                "name", team.name(),
                "employeeIds", employeeIds,
                "facilityIds", facilityIds));
        return teamId;
    }

    @Override
    @Transactional(readOnly = true)
    public void checkCoverageWithout(long teamId, long userId) throws ValidationException {
        LocalDate from = LocalDate.now(clock);
        LocalDate to = from.plusDays(COVERAGE_WINDOW_DAYS);

        List<WorkdayDto> scenario = workdayDao.getOverlapping(activeMemberIdsExcept(teamId, userId), from, to);

        checkCovered(scenario, from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public void checkCoverageReplacing(long teamId, long userId, WorkdayDto newWorkday) throws ValidationException {
        LocalDate from = LocalDate.now(clock);
        LocalDate to = from.plusDays(COVERAGE_WINDOW_DAYS);

        List<WorkdayDto> scenario =
                new ArrayList<>(workdayDao.getOverlapping(activeMemberIdsExcept(teamId, userId), from, to));
        workdayDao.getOverlapping(userId, from, to).stream()
                .filter(w -> !w.overlaps(newWorkday.contractStartDate(), newWorkday.contractEndDate()))
                .forEach(scenario::add);
        scenario.add(newWorkday);

        checkCovered(scenario, from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public void checkCoverageWithoutWorkday(long teamId, long userId, long workdayId) throws ValidationException {
        LocalDate from = LocalDate.now(clock);
        LocalDate to = from.plusDays(COVERAGE_WINDOW_DAYS);

        List<WorkdayDto> scenario =
                new ArrayList<>(workdayDao.getOverlapping(activeMemberIdsExcept(teamId, userId), from, to));
        workdayDao.getOverlapping(userId, from, to).stream()
                .filter(w -> w.id() != workdayId)
                .forEach(scenario::add);

        checkCovered(scenario, from, to);
    }


    private void checkCoverageOfNewTeam(List<Long> employeeIds) throws ValidationException {
        LocalDate from = LocalDate.now(clock);
        LocalDate to = from.plusDays(COVERAGE_WINDOW_DAYS);

        checkCovered(workdayDao.getOverlapping(employeeIds, from, to), from, to);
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
        Set<Long> available = employeeDao.getActiveWithoutTeam().stream()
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

    private List<Long> activeMemberIdsExcept(long teamId, long userId) {
        TeamDto team = teamDao.findById(teamId)
                .orElseThrow(() -> new IllegalStateException("Team not found: " + teamId));
        return team.members().stream()
                .filter(UserDto::active)
                .map(UserDto::id)
                .filter(id -> id != userId)
                .toList();
    }

    private void checkCovered(List<WorkdayDto> workdays, LocalDate from, LocalDate to) throws ValidationException {
        Optional<LocalDate> gap = coverageCalculator.firstUncoveredDate(workdays, from, to);
        if (gap.isPresent()) {
            throw new ValidationException("team.notCoveredOn", gap.get());
        }
    }
}
