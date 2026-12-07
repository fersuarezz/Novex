package giis.ips.service.client;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DuplicateEmailException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.MemberRegistration;
import giis.ips.domain.model.client.NewClientDto;
import giis.ips.domain.model.client.UpdateClientDto;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.invoice.PayerDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.user.UserIdentity;
import giis.ips.security.PasswordHasher;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.booking.BookingService;
import giis.ips.service.course.CourseService;
import giis.ips.service.invoice.InvoiceService;
import giis.ips.service.invoice.ReceiptDao;
import giis.ips.service.user.UserDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional(rollbackFor = ApplicationException.class)
public class ClientServiceImpl implements ClientService {

    private static final Logger logger = LoggerFactory.getLogger(ClientServiceImpl.class);

    static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_AGE_YEARS = 120;
    private static final String NIF_PATTERN = "\\d{8}[A-Z]";
    private static final String EMAIL_PATTERN = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";
    private static final String IBAN_PATTERN = "[A-Z]{2}\\d{2}[A-Z0-9]{10,30}";
    private static final Set<ReceiptStatus> UNSETTLED = EnumSet.of(
            ReceiptStatus.GENERATED, ReceiptStatus.ISSUED, ReceiptStatus.RETURNED);

    private final UserDao userDao;
    private final ClientDao clientDao;
    private final PasswordHasher passwordHasher;
    private final InvoiceService invoiceService;
    private final ReceiptDao receiptDao;
    private final BookingService bookingService;
    private final CourseService courseService;
    private final Clock clock;
    private final int invoiceRetentionYears;
    private final AuditLog auditLog;

    public ClientServiceImpl(UserDao userDao, ClientDao clientDao, PasswordHasher passwordHasher,
                             InvoiceService invoiceService, ReceiptDao receiptDao, BookingService bookingService,
                             CourseService courseService, Clock clock,
                             @Value("${retention.invoices-years}") int invoiceRetentionYears,
                             AuditLog auditLog) {
        this.userDao = userDao;
        this.clientDao = clientDao;
        this.passwordHasher = passwordHasher;
        this.invoiceService = invoiceService;
        this.receiptDao = receiptDao;
        this.bookingService = bookingService;
        this.courseService = courseService;
        this.clock = clock;
        this.invoiceRetentionYears = invoiceRetentionYears;
        this.auditLog = auditLog;
    }

    @Override
    public UserDto register(NewClientDto client) throws ApplicationException {
        String nif = normalizeNif(client.nif());
        String email = trim(client.email());
        String name = trim(client.name());
        String surname = trim(client.surname());
        String iban = normalizeIban(client.iban());
        validateData(nif, name, surname, email, client.birthDate(), iban);
        validatePassword(client.password(), client.passwordConfirmation());
        if (!client.acceptedTerms())
            throw new ValidationException("client.termsNotAccepted");

        // No se registra ningún dato personal: el log no se borra al darse de baja
        logger.info("Registering a new client");
        MemberRegistration registration = new MemberRegistration(client.birthDate(), iban,
                Instant.now(clock), client.acceptedCommunications());

        UserIdentity existing = userDao.findByNif(nif).orElse(null);
        long userId;
        String registrationType = "NEW";
        if (existing == null) {
            userId = createUser(nif, name, surname, email);
            userDao.setPassword(userId, passwordHasher.hash(client.password()));
            clientDao.insert(userId, registration);
        } else {
            userId = existing.id();
            // Solo quien conoce el DNI y el correo del usuario puede hacerlo socio
            if (!existing.active() || !existing.email().equalsIgnoreCase(email))
                throw new ValidationException("client.duplicateNif");
            if (clientDao.isMember(userId))
                throw new ValidationException("client.alreadyMember");
            checkCanSetPassword(userId, client.password());
            if (clientDao.hasRow(userId)) {
                clientDao.reactivate(userId, registration);
                registrationType = "REACTIVATED";
            } else {
                clientDao.insert(userId, registration);
                registrationType = "EXISTING_USER";
            }
        }
        auditLog.record(AuditActor.user(userId), AuditAction.CLIENT_REGISTERED, userId, AuditDetails.of(
                "registration", registrationType,
                "acceptsCommunications", client.acceptedCommunications()));
        return userDao.getById(userId).orElseThrow(() -> new NotFoundException("user.notFound"));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientProfileDto getProfile(long clientId) throws NotFoundException {
        return clientDao.findProfile(clientId).orElseThrow(() -> new NotFoundException("client.notFound"));
    }

    @Override
    public void updateProfile(long clientId, UpdateClientDto client) throws ApplicationException {
        ClientProfileDto current = getProfile(clientId);
        String nif = normalizeNif(client.nif());
        String email = trim(client.email());
        String name = trim(client.name());
        String surname = trim(client.surname());
        String iban = normalizeIban(client.iban());
        validateData(nif, name, surname, email, client.birthDate(), iban);

        if (!nif.equals(current.nif()) && userDao.existsByNif(nif))
            throw new ValidationException("client.duplicateNif");
        if (!email.equalsIgnoreCase(current.email()) && userDao.existsByEmail(email))
            throw new ValidationException("client.duplicateEmail");

        logger.info("Updating the profile of client {}", clientId);
        try {
            userDao.update(clientId, new UpdateUserDto(nif, name, surname, email));
        } catch (DuplicateNifException e) {
            throw new ValidationException("client.duplicateNif");
        } catch (DuplicateEmailException e) {
            throw new ValidationException("client.duplicateEmail");
        }
        clientDao.updateDetails(clientId, client.birthDate(), iban, client.acceptsCommunications());

        List<String> changed = changedFields(current,
                new ClientProfileDto(clientId, nif, name, surname, email, client.birthDate(), iban,
                        client.acceptsCommunications()));
        if (changed.isEmpty())
            return;
        // Solo qué campos cambian, no sus valores; el consentimiento sí, que hay que poder demostrarlo
        auditLog.record(AuditActor.user(clientId), AuditAction.CLIENT_PROFILE_UPDATED, clientId, AuditDetails.of(
                "changedFields", changed,
                "acceptsCommunications",
                changed.contains("acceptsCommunications") ? client.acceptsCommunications() : null));
    }

    @Override
    public void deleteAccount(long clientId) throws ApplicationException {
        ClientProfileDto profile = getProfile(clientId);
        logger.info("Deleting the account of client {}", clientId);

        if (hasUnsettledReceipts(clientId))
            throw new ValidationException("client.delete.pendingReceipts");
        boolean upcomingBookings = bookingService.listMine(clientId).stream()
                .anyMatch(booking -> booking.status() == BookingStatus.ACTIVE);
        if (upcomingBookings)
            throw new ValidationException("client.delete.upcomingBookings");

        for (ClientCourseDto course : courseService.listMine(clientId))
            courseService.unsubscribe(course.course().id(), clientId);

        Set<Role> roles = userDao.getRoles(clientId);
        boolean onlyMember = !roles.contains(Role.ADMIN) && !roles.contains(Role.EMPLOYEE)
                && !roles.contains(Role.AUDITOR);
        // Antes de borrar nada: así queda con el rol de socio y con el nombre que tenía, que es con el que se
        // reconoce en los textos anteriores del registro para mostrar al auditor su seudónimo
        auditLog.record(AuditActor.user(clientId), AuditAction.CLIENT_ACCOUNT_DELETED, clientId,
                AuditDetails.of("anonymized", onlyMember));
        clientDao.markDeleted(clientId);
        // Si es personal o auditor, su usuario sigue siéndolo. Si solo era socio se anonimiza, y sus recibos conservan
        // únicamente su nombre y NIF para seguir siendo documentos válidos (el IBAN no se conserva)
        if (onlyMember) {
            receiptDao.keepPayer(clientId, new PayerDto(profile.name() + " " + profile.surname(), profile.nif()),
                    retentionLimit());
            userDao.anonymize(clientId);
        }
    }

    @Override
    public int purgeExpiredPayerData() {
        int purged = receiptDao.purgePayers(retentionLimit());
        logger.info("Payer data of {} receipts purged after the retention period", purged);
        if (purged > 0)
            auditLog.record(AuditActor.SYSTEM, AuditAction.PAYER_DATA_PURGED, null,
                    AuditDetails.of("receipts", purged, "retentionYears", invoiceRetentionYears));
        return purged;
    }

    private static List<String> changedFields(ClientProfileDto before, ClientProfileDto after) {
        List<String> changed = new ArrayList<>();
        if (!before.nif().equals(after.nif()))
            changed.add("nif");
        if (!before.name().equals(after.name()))
            changed.add("name");
        if (!before.surname().equals(after.surname()))
            changed.add("surname");
        if (!before.email().equalsIgnoreCase(after.email()))
            changed.add("email");
        if (!Objects.equals(before.birthDate(), after.birthDate()))
            changed.add("birthDate");
        if (!Objects.equals(before.iban(), after.iban()))
            changed.add("iban");
        if (before.acceptsCommunications() != after.acceptsCommunications())
            changed.add("acceptsCommunications");
        return changed;
    }

    /** Los recibos creados hasta este momento ya han cumplido el plazo de conservación. */
    private LocalDateTime retentionLimit() {
        return LocalDateTime.now(clock).minusYears(invoiceRetentionYears);
    }

    private boolean hasUnsettledReceipts(long clientId) {
        return invoiceService.listByClient(clientId).stream().anyMatch(r -> UNSETTLED.contains(r.status()))
                || invoiceService.listNotGenerated().stream().anyMatch(r -> r.clientId() == clientId)
                || invoiceService.listPendingReissues().stream().anyMatch(r -> r.clientId() == clientId);
    }

    private long createUser(String nif, String name, String surname, String email) throws ValidationException {
        if (userDao.existsByNif(nif))
            throw new ValidationException("client.duplicateNif");
        if (userDao.existsByEmail(email))
            throw new ValidationException("client.duplicateEmail");
        try {
            return userDao.create(new NewUserDto(nif, name, surname, email, true));
        } catch (DuplicateNifException e) {
            throw new ValidationException("client.duplicateNif");
        } catch (DuplicateEmailException e) {
            throw new ValidationException("client.duplicateEmail");
        }
    }

    private void validateData(String nif, String name, String surname, String email, LocalDate birthDate, String iban)
            throws ValidationException {
        if (name.isEmpty() || surname.isEmpty())
            throw new ValidationException("client.nameRequired");
        if (!nif.matches(NIF_PATTERN))
            throw new ValidationException("client.invalidNif");
        if (!email.matches(EMAIL_PATTERN))
            throw new ValidationException("client.invalidEmail");
        LocalDate today = LocalDate.now(clock);
        if (birthDate == null || !birthDate.isBefore(today) || birthDate.isBefore(today.minusYears(MAX_AGE_YEARS)))
            throw new ValidationException("client.invalidBirthDate");
        if (!iban.matches(IBAN_PATTERN))
            throw new ValidationException("client.invalidIban");
    }

    /**
     * La contraseña es una sola para todos los roles del usuario, así que registrarse como socio no puede cambiar la de
     * quien ya la tiene: tiene que dar la actual. Y a quien tiene otros roles sin contraseña no se le puede dar una
     * así: con ella entraría con esos roles.
     */
    private void checkCanSetPassword(long userId, String password) throws ValidationException {
        Optional<String> current = userDao.findPasswordHash(userId);
        if (current.isPresent()) {
            if (!passwordHasher.matches(password, current.get()))
                throw new ValidationException("client.duplicateNif");
        } else if (!userDao.getRoles(userId).isEmpty()) {
            throw new ValidationException("client.duplicateNif");
        } else {
            userDao.setPassword(userId, passwordHasher.hash(password));
        }
    }

    private void validatePassword(String password, String confirmation) throws ValidationException {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH)
            throw new ValidationException("client.passwordTooShort", MIN_PASSWORD_LENGTH);
        if (!password.equals(confirmation))
            throw new ValidationException("client.passwordMismatch");
    }

    private static String trim(String text) {
        return text == null ? "" : text.trim();
    }

    private static String normalizeNif(String nif) {
        return trim(nif).replaceAll("\\s", "").toUpperCase(Locale.ROOT);
    }

    private static String normalizeIban(String iban) {
        return trim(iban).replaceAll("\\s", "").toUpperCase(Locale.ROOT);
    }
}
