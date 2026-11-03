package giis.ips.domain.model.ticket;

import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.domain.model.user.UserDto;

import java.util.List;
import java.util.Map;

public record TicketDetailDto(
        TicketDto ticket,
        String facilityName,
        List<TicketEventDto> events,
        Map<Long, UserDto> users,
        List<EmployeeDto> assignableEmployees
) {}
