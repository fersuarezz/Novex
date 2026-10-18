package giis.ips.service.team;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.team.CoverageDto;
import giis.ips.domain.model.team.EmployeeScheduleDto;
import giis.ips.domain.model.team.NewTeamDto;
import giis.ips.domain.model.team.TeamDto;
import giis.ips.domain.model.team.TimeRangeDto;
import giis.ips.domain.model.workday.WorkdayDto;

import java.time.DayOfWeek;
import java.util.List;

public interface TeamService {
    List<TeamDto> listTeams();
    List<EmployeeScheduleDto> listAvailableEmployees();
    List<FacilityDto> listAvailableFacilities();
    List<DayOfWeek> openingDays();
    TimeRangeDto openingHours();

    CoverageDto calculateCoverage(List<Long> employeeIds);

    long createTeam(NewTeamDto team) throws ValidationException;

    void checkCoverageWithout(long teamId, long userId) throws ValidationException;
    void checkCoverageReplacing(long teamId, long userId, WorkdayDto newWorkday) throws ValidationException;
    void checkCoverageWithoutWorkday(long teamId, long userId, long workdayId) throws ValidationException;

}
