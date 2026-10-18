package giis.ips.domain.model.availability;

import java.util.List;

public record TeamAvailabilityDto(long id, String name, List<EmployeeStatusDto> employees) {

    public long availableCount() {
        return employees.stream().filter(employee -> employee.status() == EmployeeStatus.AVAILABLE).count();
    }
}
