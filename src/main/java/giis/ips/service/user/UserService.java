package giis.ips.service.user;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;

import java.util.List;
import java.util.Set;

public interface UserService {
    List<UserDto> listActiveUsers();
    UserDto changeToUser(long id) throws NotFoundException;
    Set<Role> getRoles(long userId);
}
