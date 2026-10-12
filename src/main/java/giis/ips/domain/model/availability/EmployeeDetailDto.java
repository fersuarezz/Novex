package giis.ips.domain.model.availability;

import giis.ips.domain.model.user.UserDto;

public record EmployeeDetailDto(UserDto user,
                                String teamName,
                                EmployeeStatus status) {}
