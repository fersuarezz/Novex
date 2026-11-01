package giis.ips.service.employee;

import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.UserDto;

import java.util.List;
import java.util.Optional;

public interface EmployeeDao {
    List<EmployeeDto> getAllActive();
    Optional<EmployeeDto> getActiveById(long id);

    /**
     * Empleados activos sin equipo que pueden formar parte de uno; los entrenadores no se incluyen.
     */
    List<UserDto> getActiveWithoutTeam();
    List<EmployeeDto> getActiveInstructors();
    Optional<EmployeeDto> getActiveInstructorById(long id);

    List<Long> findActiveTeammateIds(long teamId, long excludedUserId);

    List<UserDto> getWorkingOnFacilityOrderedByOpenedTickets(long facilityId);

    /**
     * Crea la fila de empleado de un usuario que ya existe.
     *
     * @param instructor si el empleado es entrenador
     */
    void insert(long userId, boolean instructor);
}
