package giis.ips.domain.model.team;

import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.user.UserDto;

import java.util.List;

public record TeamDto(
        long id,
        String name,
        List<UserDto> members,
        List<FacilityDto> facilities
) {
}
