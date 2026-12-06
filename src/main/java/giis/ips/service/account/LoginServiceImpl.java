package giis.ips.service.account;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.user.UserCredentials;
import giis.ips.security.PasswordHasher;
import giis.ips.service.auditor.AuditorAccountService;
import giis.ips.service.user.UserDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginServiceImpl implements LoginService {

    /** El mismo mensaje con el correo mal y con la contraseña mal: no se dice cuál de los dos falla. */
    private static final String INVALID_CREDENTIALS = "client.invalidCredentials";

    private final UserDao userDao;
    private final AuditorAccountService auditorAccountService;
    private final PasswordHasher passwordHasher;

    public LoginServiceImpl(UserDao userDao, AuditorAccountService auditorAccountService,
                            PasswordHasher passwordHasher) {
        this.userDao = userDao;
        this.auditorAccountService = auditorAccountService;
        this.passwordHasher = passwordHasher;
    }

    @Override
    @Transactional(readOnly = true, noRollbackFor = ApplicationException.class)
    public long authenticate(String email, String password) throws ApplicationException {
        if (email == null || password == null)
            throw new ValidationException(INVALID_CREDENTIALS);

        UserCredentials credentials = userDao.findCredentialsByEmail(email.trim())
                .filter(c -> passwordHasher.matches(password, c.passwordHash()))
                .orElseThrow(() -> new ValidationException(INVALID_CREDENTIALS));

        if (userDao.getRoles(credentials.userId()).isEmpty()) {
            // Solo se dice que ha caducado a quien sabe la contraseña
            if (auditorAccountService.hasExpiredAccount(credentials.userId()))
                throw new ValidationException("auditor.expired");
            throw new ValidationException(INVALID_CREDENTIALS);
        }
        return credentials.userId();
    }
}
