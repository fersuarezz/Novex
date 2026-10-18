package giis.ips.domain.model.availability;

import java.util.List;

public record FacilityAvailabilityDto(long id, String name, Long teamId, List<EmployeeStatusDto> employees) {

    public long availableCount() {
        return employees.stream().filter(employee -> employee.status() == EmployeeStatus.AVAILABLE).count();
    }
}
