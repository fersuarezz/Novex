package giis.ips.domain.model.availability;

import giis.ips.domain.model.user.UserDto;

public record EmployeeStatusDto(UserDto user, EmployeeStatus status) {}
