package giis.ips.service.availability;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.availability.*;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.team.TeamDao;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.workday.WorkdayDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AvailabilityServiceImpl implements AvailabilityService {

    private final static Logger logger = LoggerFactory.getLogger(AvailabilityServiceImpl.class);

    private record DaySnapshot(Map<Long, WorkdayDto> workdaysByUserId, Set<Long> absentUserIds) {}
    

    private final EmployeeDao employeeDao;
    private final TeamDao teamDao;
    private final FacilityDao facilityDao;
    private final WorkdayDao workdayDao;
    private final AbsenceRequestDao absenceRequestDao;
    private final ClubHours clubHours;

    private DaySnapshot loadDaySnapshot(LocalDate date) {
        return new DaySnapshot(
                workdayDao.getActiveOn(date).stream()
                        .collect(Collectors.toMap(
                                WorkdayDto::userId, Function.identity(),
                                (first, second) -> first)),
                absenceRequestDao.findApprovedCovering(date).stream()
                        .map(AbsenceRequestDto::userId).collect(Collectors.toSet()));
    }

    private EmployeeStatusDto statusOf(EmployeeDto employee, DaySnapshot daySnapshot, LocalDateTime instant) {
        return new EmployeeStatusDto(employee, EmployeeAvailabilityRules.statusAt(
                daySnapshot.workdaysByUserId().get(employee.id()),
                daySnapshot.absentUserIds().contains(employee.id()),
                clubHours, instant));
    }


    private Map<Long, List<EmployeeStatusDto>> statusesByTeamId(LocalDateTime instant) {
        DaySnapshot daySnapshot = loadDaySnapshot(instant.toLocalDate());
        return employeeDao.getAllActive().stream()
                .filter(employee -> employee.teamId() != null)
                .map(employee -> statusOf(employee, daySnapshot, instant))
                .collect(Collectors.groupingBy(employeeStatus -> employeeStatus.employee().teamId()));
    }


    @Override
    public List<TeamAvailabilityDto> getAvailabilityByTeams(LocalDateTime instant) {
        logger.info("Fetching availability by teams at: {}", instant);
        var statusesByTeamId = statusesByTeamId(instant);
        return teamDao.getAll().stream()
                .map(team -> new TeamAvailabilityDto(team.id(), team.name(),
                        statusesByTeamId.getOrDefault(team.id(), List.of())))
                .toList();
    }

    @Override
    public List<FacilityAvailabilityDto> getAvailabilityByFacilities(LocalDateTime instant) {
        logger.info("Fetching availability by facilities at: {}", instant);
        var statusesByTeamId = statusesByTeamId(instant);
        return facilityDao.getAll().stream()
                .map(facility -> new FacilityAvailabilityDto(facility.id(), facility.name(), facility.teamId(),
                        facility.teamId() == null ? List.of()
                                : statusesByTeamId.getOrDefault(facility.teamId(), List.of())))
                .toList();
    }


    @Override
    public EmployeeDetailDto getEmployeeDetail(long userId, LocalDateTime instant) throws NotFoundException {
        logger.info("Fetching availability detail of employee with ID: {} at: {}", userId, instant);

        EmployeeDto employee = employeeDao.getActiveById(userId)
                .orElseThrow(() -> new NotFoundException("employee.notFound"));

        LocalDate date = instant.toLocalDate();
        WorkdayDto workday = workdayDao.getActiveOn(List.of(userId), date)
                .stream().findFirst().orElse(null);

        EmployeeStatus status = EmployeeAvailabilityRules.statusAt(
                workday,
                absenceRequestDao.hasApprovedCovering(userId, date),
                clubHours, instant);

        String teamName = employee.teamId() == null ? null
                : teamDao.findById(employee.teamId()).map(TeamDto::name).orElse(null);

        return new EmployeeDetailDto(employee, teamName, status);
    }

}
