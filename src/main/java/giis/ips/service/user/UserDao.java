package giis.ips.service.user;

import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.UserDto;

import java.util.List;
import java.util.Optional;

public interface UserDao {
    List<UserDto> getAllActive();
    Optional<UserDto> getById(long id);
    List<UserDto> getActiveEmployeesWithoutTeam();

    boolean existsByNif(String nif);
    boolean existsByEmail(String email);

    long create(NewUserDto newUser);
}
