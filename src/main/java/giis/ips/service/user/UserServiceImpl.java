package giis.ips.service.user;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.UserDto;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    private final UserDao userDao;

    public UserServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public List<UserDto> listActiveUsers() {
        return userDao.getAllActive();
    }

    @Override
    public UserDto changeToUser(long id) throws NotFoundException {
        return userDao.getById(id)
                .filter(UserDto::active)
                .orElseThrow(() -> new NotFoundException("error.user.notFound"));
    }

}
