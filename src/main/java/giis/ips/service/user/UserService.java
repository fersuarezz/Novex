package giis.ips.service.user;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.UserDto;

import java.util.List;

public interface UserService {
    List<UserDto> listActiveUsers();
    UserDto changeToUser(long id) throws NotFoundException;
}
