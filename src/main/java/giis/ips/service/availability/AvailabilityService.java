package giis.ips.service.availability;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.availability.EmployeeDetailDto;
import giis.ips.domain.model.availability.FacilityAvailabilityDto;
import giis.ips.domain.model.availability.TeamAvailabilityDto;

import java.time.LocalDateTime;
import java.util.List;

public interface AvailabilityService {
    List<FacilityAvailabilityDto> getAvailabilityByFacilities(LocalDateTime instant);
    List<TeamAvailabilityDto> getAvailabilityByTeams(LocalDateTime instant);
    EmployeeDetailDto getEmployeeDetail(long userId, LocalDateTime instant) throws  NotFoundException;

}
