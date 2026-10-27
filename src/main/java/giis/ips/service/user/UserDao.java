package giis.ips.service.user;

import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;

import java.util.List;
import java.util.Optional;

public interface UserDao {
    List<UserDto> getAllActive();
    Optional<UserDto> getById(long id);

    List<EmployeeDto> getAllActiveEmployees();
    List<UserDto> getActiveEmployeesWithoutTeam();
    Optional<EmployeeDto> getActiveEmployeeById(long id);

    boolean existsByNif(String nif);
    boolean existsByEmail(String email);

    List<Long> findActiveTeammateIds(long teamId, long excludedUserId);

    boolean isAdmin(long userId);

    boolean hasFamily(long userId);

    long create(NewUserDto newUser);

    void update(long userId, UpdateUserDto user);

    void deactivate(long userId);

    List<UserDto> getWorkingOnFacilityOrderedByOpenedTickets(long facilityId);
}
