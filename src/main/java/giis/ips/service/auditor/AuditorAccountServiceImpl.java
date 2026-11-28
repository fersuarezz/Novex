package giis.ips.service.auditor;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.auditor.AuditorAccountDto;
import giis.ips.domain.model.auditor.AuditorCredentials;
import giis.ips.domain.model.auditor.IssuedAuditorAccount;
import giis.ips.domain.model.auditor.NewAuditorAccountDto;
import giis.ips.domain.model.auditor.UpdateAuditorAccountDto;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserIdentity;
import giis.ips.security.PasswordHasher;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.user.UserDao;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = ApplicationException.class)
public class AuditorAccountServiceImpl implements AuditorAccountService {

    private static final Logger logger = LoggerFactory.getLogger(AuditorAccountServiceImpl.class);

    private static final String NIF_PATTERN = "\\d{8}[A-Z]";
    private static final String EMAIL_PATTERN = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";

    private final UserDao userDao;
    private final AuditorAccountDao auditorAccountDao;
    private final PasswordHasher passwordHasher;
    private final AuditorPasswordGenerator passwordGenerator;
    private final Clock clock;
    private final AuditLog auditLog;

    @Override
    @Transactional(readOnly = true)
    public List<AuditorAccountDto> list() {
        return auditorAccountDao.getAll();
    }

    @Override
    public IssuedAuditorAccount create(NewAuditorAccountDto account) throws ApplicationException {
        PersonData person = validPerson(account.nif(), account.name(), account.surname(), account.email());
        LocalDate expiresOn = account.expiresOn();
        if (expiresOn == null || expiresOn.isBefore(today()))
            throw new ValidationException("auditor.invalidExpiry");

        String password = passwordGenerator.generate();
        String hash = passwordHasher.hash(password);
        Optional<UserIdentity> existing = userDao.findByNif(person.nif());
        long userId;
        if (existing.isEmpty()) {
            userId = createUser(person);
            auditorAccountDao.insert(userId, hash, expiresOn);
        } else {
            userId = existing.get().id();
            checkCanBeRestored(userId);
            if (!person.email().equalsIgnoreCase(existing.get().email()))
                checkEmailIsFree(person.email());
            updateUser(userId, person);
            userDao.activate(userId);
            auditorAccountDao.restore(userId, hash, expiresOn);
        }
        logger.info("Auditor account created for user {}, valid until {}", userId, expiresOn);
        record(AuditAction.AUDITOR_ACCOUNT_CREATED, userId,
                AuditDetails.of("auditorId", userId, "expiresOn", expiresOn));
        return new IssuedAuditorAccount(person.name(), person.surname(), person.email(), password, expiresOn, false);
    }

    @Override
    public void update(long auditorId, UpdateAuditorAccountDto account) throws ApplicationException {
        AuditorAccountDto current = existingAccount(auditorId);
        PersonData person = validPerson(account.nif(), account.name(), account.surname(), account.email());
        LocalDate expiresOn = account.expiresOn();
        // Una caducidad que ya ha pasado se puede dejar como está, para corregir otros datos sin reactivar la cuenta
        if (expiresOn == null || !expiresOn.equals(current.expiresOn()) && expiresOn.isBefore(today()))
            throw new ValidationException("auditor.invalidExpiry");
        if (!person.nif().equals(current.nif()) && userDao.existsByNif(person.nif()))
            throw new ValidationException("auditor.duplicateNif");
        if (!person.email().equalsIgnoreCase(current.email()))
            checkEmailIsFree(person.email());

        List<String> changed = changedFields(current, person, expiresOn);
        if (changed.isEmpty())
            return;
        logger.info("Updating the account of auditor {}", auditorId);
        updateUser(auditorId, person);
        auditorAccountDao.updateExpiry(auditorId, expiresOn);
        // Solo qué campos cambian, no sus valores; la caducidad sí, que es lo que abre o cierra el acceso
        record(AuditAction.AUDITOR_ACCOUNT_UPDATED, auditorId, AuditDetails.of(
                "auditorId", auditorId,
                "changedFields", changed,
                "expiresOn", changed.contains("expiresOn") ? expiresOn : null));
    }

    @Override
    public IssuedAuditorAccount resetPassword(long auditorId) throws ApplicationException {
        AuditorAccountDto account = existingAccount(auditorId);
        if (account.expiredOn(today()))
            throw new ValidationException("auditor.expiredPassword");

        String password = passwordGenerator.generate();
        auditorAccountDao.updatePassword(auditorId, passwordHasher.hash(password));
        logger.info("New password for auditor {}", auditorId);
        record(AuditAction.AUDITOR_PASSWORD_RESET, auditorId, AuditDetails.of("auditorId", auditorId));
        return new IssuedAuditorAccount(account.name(), account.surname(), account.email(), password,
                account.expiresOn(), true);
    }

    @Override
    public void delete(long auditorId) throws ApplicationException {
        existingAccount(auditorId);
        logger.info("Deleting the account of auditor {}", auditorId);
        auditorAccountDao.delete(auditorId);
        // Si además es socio o personal, su usuario sigue siéndolo
        if (userDao.getRoles(auditorId).isEmpty())
            userDao.deactivate(auditorId);
        record(AuditAction.AUDITOR_ACCOUNT_DELETED, auditorId, AuditDetails.of("auditorId", auditorId));
    }

    @Override
    @Transactional(readOnly = true, noRollbackFor = ApplicationException.class)
    public Optional<Long> authenticate(String email, String password) throws ApplicationException {
        Optional<AuditorCredentials> credentials = auditorAccountDao.findCredentialsByEmail(trim(email))
                .filter(c -> passwordHasher.matches(password, c.passwordHash()));
        if (credentials.isEmpty())
            return Optional.empty();
        // Solo se dice que ha caducado a quien sabe la contraseña
        if (credentials.get().expiresOn().isBefore(today()))
            throw new ValidationException("auditor.expired");
        return Optional.of(credentials.get().auditorId());
    }

    /** El registro de auditoría no se puede borrar: los detalles no llevan datos personales ni contraseñas. */
    private void record(AuditAction action, long auditorId, AuditDetails details) {
        auditLog.record(AuditActor.CURRENT_USER, action, auditorId, details);
    }

    private AuditorAccountDto existingAccount(long auditorId) throws NotFoundException {
        return auditorAccountDao.findById(auditorId)
                .orElseThrow(() -> new NotFoundException("auditor.notFound"));
    }

    /** Los datos de la persona, sin espacios de más y comprobados. */
    private static PersonData validPerson(String nif, String name, String surname, String email)
            throws ValidationException {
        PersonData person = new PersonData(trim(nif).replaceAll("\\s", "").toUpperCase(Locale.ROOT), trim(name),
                trim(surname), trim(email));
        if (person.name().isEmpty() || person.surname().isEmpty())
            throw new ValidationException("auditor.nameRequired");
        if (!person.nif().matches(NIF_PATTERN))
            throw new ValidationException("auditor.invalidNif");
        if (!person.email().matches(EMAIL_PATTERN))
            throw new ValidationException("auditor.invalidEmail");
        return person;
    }

    private long createUser(PersonData person) throws ValidationException {
        checkEmailIsFree(person.email());
        try {
            return userDao.create(new NewUserDto(person.nif(), person.name(), person.surname(), person.email(), true));
        } catch (DuplicateNifException e) {
            throw new ValidationException("auditor.duplicateNif");
        } catch (DuplicateEmailException e) {
            throw new ValidationException("auditor.duplicateEmail");
        }
    }

    private void updateUser(long userId, PersonData person) throws ValidationException {
        try {
            userDao.update(userId,
                    new UpdateUserDto(person.nif(), person.name(), person.surname(), person.email()));
        } catch (DuplicateNifException e) {
            throw new ValidationException("auditor.duplicateNif");
        } catch (DuplicateEmailException e) {
            throw new ValidationException("auditor.duplicateEmail");
        }
    }

    private void checkEmailIsFree(String email) throws ValidationException {
        if (userDao.existsByEmail(email))
            throw new ValidationException("auditor.duplicateEmail");
    }

    /**
     * Con el NIF de un usuario que ya existe solo se puede recuperar una cuenta de auditor eliminada. No se hace
     * auditor a quien es socio o personal del club.
     */
    private void checkCanBeRestored(long userId) throws ValidationException {
        if (auditorAccountDao.findById(userId).isPresent())
            throw new ValidationException("auditor.duplicateAccount");
        if (!auditorAccountDao.isDeleted(userId) || !userDao.getRoles(userId).isEmpty())
            throw new ValidationException("auditor.duplicateNif");
    }

    private static List<String> changedFields(AuditorAccountDto before, PersonData after, LocalDate expiresOn) {
        List<String> changed = new ArrayList<>();
        if (!before.nif().equals(after.nif()))
            changed.add("nif");
        if (!before.name().equals(after.name()))
            changed.add("name");
        if (!before.surname().equals(after.surname()))
            changed.add("surname");
        if (!before.email().equalsIgnoreCase(after.email()))
            changed.add("email");
        if (!before.expiresOn().equals(expiresOn))
            changed.add("expiresOn");
        return changed;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }

    private record PersonData(String nif, String name, String surname, String email) {
    }
}
