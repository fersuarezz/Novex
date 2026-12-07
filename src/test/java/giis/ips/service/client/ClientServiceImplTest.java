package giis.ips.service.client;

import giis.ips.service.audit.AuditLog;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.DuplicateNifException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.MemberRegistration;
import giis.ips.domain.model.client.NewClientDto;
import giis.ips.domain.model.client.UpdateClientDto;
import giis.ips.domain.model.course.ClientCourseDto;
import giis.ips.domain.model.course.CourseDto;
import giis.ips.domain.model.invoice.NotGeneratedReceiptDto;
import giis.ips.domain.model.invoice.PayerDto;
import giis.ips.domain.model.invoice.ReceiptDto;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.domain.model.user.NewUserDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.user.UserIdentity;
import giis.ips.security.PasswordHasher;
import giis.ips.service.booking.BookingService;
import giis.ips.service.course.CourseService;
import giis.ips.service.invoice.InvoiceService;
import giis.ips.service.invoice.ReceiptDao;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-23T10:00:00Z");
    private static final long CLIENT_ID = 7L;

    @Mock
    private UserDao userDao;
    @Mock
    private ClientDao clientDao;
    @Mock
    private InvoiceService invoiceService;
    @Mock
    private ReceiptDao receiptDao;
    @Mock
    private BookingService bookingService;
    @Mock
    private CourseService courseService;
    @Mock
    private AuditLog auditLog;

    private final PasswordHasher passwordHasher = new PasswordHasher();
    private ClientServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ClientServiceImpl(userDao, clientDao, passwordHasher, invoiceService, receiptDao, bookingService,
                courseService, Clock.fixed(NOW, ZoneOffset.UTC), 6, auditLog);
    }

    private static NewClientDto newClient() {
        return new NewClientDto("12345678Z", "Ana", "Pérez", "ana@example.com", LocalDate.of(1990, 5, 1),
                "ES11 2100 0418 4502 0005 1336", "secreta123", "secreta123", true);
    }

    private static String key(ApplicationException e) {
        return e.getKey();
    }

    // ---------- Registro ----------

    @Test
    void registraUnSocioNuevoGuardandoSuContrasenaConHashYLaAceptacionDeTerminos() throws ApplicationException {
        UserDto created = new UserDto(CLIENT_ID, "Ana", "Pérez", true);
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.empty());
        when(userDao.create(any())).thenReturn(CLIENT_ID);
        when(userDao.getById(CLIENT_ID)).thenReturn(Optional.of(created));

        UserDto result = service.register(newClient());

        assertEquals(created, result);
        ArgumentCaptor<NewUserDto> user = ArgumentCaptor.forClass(NewUserDto.class);
        verify(userDao).create(user.capture());
        assertEquals("12345678Z", user.getValue().nif());
        assertTrue(user.getValue().active());
        ArgumentCaptor<MemberRegistration> member = ArgumentCaptor.forClass(MemberRegistration.class);
        verify(clientDao).insert(eq(CLIENT_ID), member.capture());
        assertEquals("ES1121000418450200051336", member.getValue().iban());
        assertEquals(NOW, member.getValue().termsAcceptedAt());
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userDao).setPassword(eq(CLIENT_ID), hash.capture());
        assertNotEquals("secreta123", hash.getValue());
        assertTrue(passwordHasher.matches("secreta123", hash.getValue()));
        // El registro de auditoría no se puede borrar: no lleva datos personales
        verify(auditLog).record(AuditActor.user(CLIENT_ID), AuditAction.CLIENT_REGISTERED, CLIENT_ID,
                AuditDetails.of("registration", "NEW", "acceptsCommunications", false));
    }

    @Test
    void normalizaElNifYElIbanAntesDeGuardarlos() throws ApplicationException {
        NewClientDto client = new NewClientDto(" 12345678z ", "Ana", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 1), "es11 2100 0418 4502 0005 1336", "secreta123", "secreta123", true);
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.empty());
        when(userDao.create(any())).thenReturn(CLIENT_ID);
        when(userDao.getById(CLIENT_ID)).thenReturn(Optional.of(new UserDto(CLIENT_ID, "Ana", "Pérez", true)));

        service.register(client);

        ArgumentCaptor<MemberRegistration> member = ArgumentCaptor.forClass(MemberRegistration.class);
        verify(clientDao).insert(eq(CLIENT_ID), member.capture());
        assertEquals("ES1121000418450200051336", member.getValue().iban());
    }

    @Test
    void sinAceptarLosTerminosNoSeRegistra() {
        NewClientDto c = newClient();
        NewClientDto client = new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), c.birthDate(), c.iban(),
                c.password(), c.passwordConfirmation(), false);

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(client));

        assertEquals("client.termsNotAccepted", key(e));
        verifyNoInteractions(userDao, clientDao);
    }

    @Test
    void unaContrasenaCortaNoSeAcepta() {
        NewClientDto c = newClient();
        NewClientDto client = new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), c.birthDate(), c.iban(),
                "corta", "corta", true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(client));

        assertEquals("client.passwordTooShort", key(e));
    }

    @Test
    void lasContrasenasTienenQueCoincidir() {
        NewClientDto c = newClient();
        NewClientDto client = new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), c.birthDate(), c.iban(),
                "secreta123", "secreta124", true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(client));

        assertEquals("client.passwordMismatch", key(e));
    }

    @Test
    void rechazaDatosNoValidos() {
        NewClientDto c = newClient();
        assertEquals("client.invalidNif", key(assertThrows(ValidationException.class, () -> service.register(
                new NewClientDto("1234", c.name(), c.surname(), c.email(), c.birthDate(), c.iban(), "secreta123", "secreta123", true)))));
        assertEquals("client.invalidEmail", key(assertThrows(ValidationException.class, () -> service.register(
                new NewClientDto(c.nif(), c.name(), c.surname(), "sin-arroba", c.birthDate(), c.iban(), "secreta123", "secreta123", true)))));
        assertEquals("client.invalidIban", key(assertThrows(ValidationException.class, () -> service.register(
                new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), c.birthDate(), "123", "secreta123", "secreta123", true)))));
        assertEquals("client.invalidBirthDate", key(assertThrows(ValidationException.class, () -> service.register(
                new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), LocalDate.of(2027, 1, 1), c.iban(), "secreta123", "secreta123", true)))));
        assertEquals("client.invalidBirthDate", key(assertThrows(ValidationException.class, () -> service.register(
                new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), null, c.iban(), "secreta123", "secreta123", true)))));
        assertEquals("client.nameRequired", key(assertThrows(ValidationException.class, () -> service.register(
                new NewClientDto(c.nif(), " ", c.surname(), c.email(), c.birthDate(), c.iban(), "secreta123", "secreta123", true)))));
    }

    @Test
    void siElCorreoYaEsDeOtroUsuarioNoSeRegistra() {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.empty());
        when(userDao.existsByEmail("ana@example.com")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(newClient()));

        assertEquals("client.duplicateEmail", key(e));
        verify(userDao, never()).create(any());
    }

    @Test
    void siElNifSeRepiteEnLaBaseDeDatosSeTraduceAErrorDeNegocio() {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.empty());
        when(userDao.create(any())).thenThrow(new DuplicateNifException(new RuntimeException()));

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(newClient()));

        assertEquals("client.duplicateNif", key(e));
        verify(clientDao, never()).insert(anyLong(), any());
    }

    @Test
    void unEmpleadoOAdministradorConSuNifYCorreoPasaATenerTambienElRolDeSocio() throws ApplicationException {
        UserDto staff = new UserDto(2, "Carlos", "Ruiz", true);
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "ANA@example.com", true)));
        when(clientDao.isMember(2)).thenReturn(false);
        when(clientDao.hasRow(2)).thenReturn(false);
        when(userDao.findPasswordHash(2)).thenReturn(Optional.of(passwordHasher.hash("secreta123")));
        when(userDao.getById(2)).thenReturn(Optional.of(staff));

        UserDto result = service.register(newClient());

        assertEquals(staff, result);
        verify(userDao, never()).create(any());
        verify(clientDao).insert(eq(2L), any());
        // Su contraseña es una sola, para todos sus roles: registrarse como socio no la cambia
        verify(userDao, never()).setPassword(anyLong(), any());
    }

    @Test
    void quienYaTieneContrasenaNoPuedeCambiarlaRegistrandoseComoSocio() {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "ana@example.com", true)));
        when(clientDao.isMember(2)).thenReturn(false);
        when(userDao.findPasswordHash(2)).thenReturn(Optional.of(passwordHasher.hash("la-de-verdad")));

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(newClient()));

        assertEquals("client.duplicateNif", key(e));
        verify(userDao, never()).setPassword(anyLong(), any());
        verify(clientDao, never()).insert(anyLong(), any());
        verify(clientDao, never()).reactivate(anyLong(), any());
    }

    @Test
    void quienTieneOtrosRolesSinContrasenaNoPuedeFijarlaRegistrandoseComoSocio() {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "ana@example.com", true)));
        when(clientDao.isMember(2)).thenReturn(false);
        when(userDao.findPasswordHash(2)).thenReturn(Optional.empty());
        when(userDao.getRoles(2)).thenReturn(Set.of(Role.ADMIN));

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(newClient()));

        assertEquals("client.duplicateNif", key(e));
        verify(userDao, never()).setPassword(anyLong(), any());
        verify(clientDao, never()).insert(anyLong(), any());
    }

    @Test
    void quienNoTieneNingunRolNiContrasenaLaFijaAlHacerseSocio() throws ApplicationException {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "ana@example.com", true)));
        when(clientDao.isMember(2)).thenReturn(false);
        when(userDao.findPasswordHash(2)).thenReturn(Optional.empty());
        when(userDao.getRoles(2)).thenReturn(Set.of());
        when(userDao.getById(2)).thenReturn(Optional.of(new UserDto(2, "Ana", "Pérez", true)));

        service.register(newClient());

        verify(userDao).setPassword(eq(2L), any());
        verify(clientDao).insert(eq(2L), any());
    }

    @Test
    void conElNifDeUnUsuarioPeroOtroCorreoNoSeLeHaceSocio() {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "otro@example.com", true)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(newClient()));

        assertEquals("client.duplicateNif", key(e));
        verify(clientDao, never()).insert(anyLong(), any());
        verify(clientDao, never()).reactivate(anyLong(), any());
    }

    @Test
    void quienYaEsSocioNoSeRegistraDeNuevo() {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "ana@example.com", true)));
        when(clientDao.isMember(2)).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.register(newClient()));

        assertEquals("client.alreadyMember", key(e));
    }

    @Test
    void quienSeDioDeBajaComoSocioPeroSigueSiendoPersonalVuelveAHacerseSocio() throws ApplicationException {
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.of(new UserIdentity(2, "ana@example.com", true)));
        when(clientDao.isMember(2)).thenReturn(false);
        when(clientDao.hasRow(2)).thenReturn(true);
        when(userDao.findPasswordHash(2)).thenReturn(Optional.of(passwordHasher.hash("secreta123")));
        when(userDao.getById(2)).thenReturn(Optional.of(new UserDto(2, "Ana", "Pérez", true)));

        service.register(newClient());

        verify(clientDao).reactivate(eq(2L), any());
        verify(clientDao, never()).insert(anyLong(), any());
    }

    // ---------- Mi perfil ----------

    private ClientProfileDto profile() {
        return new ClientProfileDto(CLIENT_ID, "12345678Z", "Ana", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 1), "ES1121000418450200051336", false);
    }

    @Test
    void sinSerSocioNoHayPerfil() {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getProfile(CLIENT_ID));
    }

    @Test
    void rectificaLosDatosDelUsuarioYLosDelSocio() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));

        service.updateProfile(CLIENT_ID, new UpdateClientDto("12345678Z", "Ana María", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 2), "ES9121000418450200051332", false));

        verify(userDao).update(CLIENT_ID, new UpdateUserDto("12345678Z", "Ana María", "Pérez", "ana@example.com"));
        verify(clientDao).updateDetails(CLIENT_ID, LocalDate.of(1990, 5, 2), "ES9121000418450200051332", false);
        // No cambia ni el NIF ni el correo: no hace falta comprobar que no estén repetidos
        verify(userDao, never()).existsByNif(any());
        verify(userDao, never()).existsByEmail(any());
        // Quedan los campos que cambian, no sus valores
        verify(auditLog).record(AuditActor.user(CLIENT_ID), AuditAction.CLIENT_PROFILE_UPDATED, CLIENT_ID,
                AuditDetails.of("changedFields", List.of("name", "birthDate", "iban")));
    }

    @Test
    void noSePuedeCambiarElCorreoPorUnoQueYaEsDeOtro() {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        when(userDao.existsByEmail("otra@example.com")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.updateProfile(CLIENT_ID,
                new UpdateClientDto("12345678Z", "Ana", "Pérez", "otra@example.com", LocalDate.of(1990, 5, 1),
                        "ES1121000418450200051336", false)));

        assertEquals("client.duplicateEmail", key(e));
        verify(userDao, never()).update(anyLong(), any());
    }

    @Test
    void noSePuedeCambiarElNifPorUnoQueYaEsDeOtro() {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        when(userDao.existsByNif("87654321X")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class, () -> service.updateProfile(CLIENT_ID,
                new UpdateClientDto("87654321X", "Ana", "Pérez", "ana@example.com", LocalDate.of(1990, 5, 1),
                        "ES1121000418450200051336", false)));

        assertEquals("client.duplicateNif", key(e));
    }

    @Test
    void laRectificacionValidaLosDatos() {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));

        ValidationException e = assertThrows(ValidationException.class, () -> service.updateProfile(CLIENT_ID,
                new UpdateClientDto("12345678Z", "Ana", "Pérez", "ana@example.com", LocalDate.of(1990, 5, 1), "xx", false)));

        assertEquals("client.invalidIban", key(e));
        verify(userDao, never()).update(anyLong(), any());
    }

    // ---------- Baja ----------

    private void noPendingReceipts() {
        when(invoiceService.listByClient(CLIENT_ID)).thenReturn(List.of());
        when(invoiceService.listNotGenerated()).thenReturn(List.of());
        when(invoiceService.listPendingReissues()).thenReturn(List.of());
    }

    private ReceiptDto receipt(ReceiptStatus status) {
        return new ReceiptDto(1, CLIENT_ID, LocalDate.now(), LocalDate.now(), null, status, null, null, 0, null, List.of());
    }

    private ClientBookingDto booking(BookingStatus status) {
        ClientBookingDto booking = mock(ClientBookingDto.class);
        when(booking.status()).thenReturn(status);
        return booking;
    }

    @Test
    void darseDeBajaBorraLosDatosYAnonimizaAlUsuarioQueSoloEraSocio() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        noPendingReceipts();
        ClientBookingDto booking = booking(BookingStatus.CANCELLED);
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of(booking));
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(userDao.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));

        service.deleteAccount(CLIENT_ID);

        verify(clientDao).markDeleted(CLIENT_ID);
        verify(userDao).anonymize(CLIENT_ID);
        var order = org.mockito.Mockito.inOrder(auditLog, clientDao);
        order.verify(auditLog).record(AuditActor.user(CLIENT_ID), AuditAction.CLIENT_ACCOUNT_DELETED, CLIENT_ID,
                AuditDetails.of("anonymized", true));
        order.verify(clientDao).markDeleted(CLIENT_ID);
    }

    @Test
    void antesDeAnonimizarGuardaEnSusRecibosSoloSuNombreYNif() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        noPendingReceipts();
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(userDao.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));

        service.deleteAccount(CLIENT_ID);

        var order = org.mockito.Mockito.inOrder(receiptDao, userDao);
        order.verify(receiptDao).keepPayer(CLIENT_ID, new PayerDto("Ana Pérez", "12345678Z"),
                LocalDateTime.of(2020, 11, 23, 10, 0));
        order.verify(userDao).anonymize(CLIENT_ID);
    }

    @Test
    void siTambienEsPersonalSeConservanSusDatosDeUsuario() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        noPendingReceipts();
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(userDao.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT, Role.EMPLOYEE));

        service.deleteAccount(CLIENT_ID);

        verify(clientDao).markDeleted(CLIENT_ID);
        verify(userDao, never()).anonymize(anyLong());
        // Su nombre y NIF siguen en su usuario: no hace falta copiarlos
        verifyNoInteractions(receiptDao);
        verify(auditLog).record(AuditActor.user(CLIENT_ID), AuditAction.CLIENT_ACCOUNT_DELETED, CLIENT_ID,
                AuditDetails.of("anonymized", false));
    }

    @Test
    void siTambienEsAuditorSuUsuarioNoSeAnonimiza() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        noPendingReceipts();
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(userDao.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT, Role.AUDITOR));

        service.deleteAccount(CLIENT_ID);

        verify(clientDao).markDeleted(CLIENT_ID);
        verify(userDao, never()).anonymize(anyLong());
    }

    @Test
    void alDarseDeBajaSaleDeSusCursos() throws ApplicationException {
        CourseDto course = mock(CourseDto.class);
        when(course.id()).thenReturn(40L);
        ClientCourseDto enrolled = new ClientCourseDto(course, null, null);
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        noPendingReceipts();
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of(enrolled));
        when(userDao.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));

        service.deleteAccount(CLIENT_ID);

        verify(courseService).unsubscribe(40L, CLIENT_ID);
    }

    @Test
    void noSePuedeDarDeBajaConUnReciboSinCobrar() {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        when(invoiceService.listByClient(CLIENT_ID)).thenReturn(List.of(receipt(ReceiptStatus.RETURNED)));

        ValidationException e = assertThrows(ValidationException.class, () -> service.deleteAccount(CLIENT_ID));

        assertEquals("client.delete.pendingReceipts", key(e));
        verify(clientDao, never()).markDeleted(anyLong());
    }

    @Test
    void conRecibosCobradosSiSePuedeDarDeBaja() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        when(invoiceService.listByClient(CLIENT_ID)).thenReturn(List.of(receipt(ReceiptStatus.COLLECTED)));
        when(invoiceService.listNotGenerated()).thenReturn(List.of());
        when(invoiceService.listPendingReissues()).thenReturn(List.of());
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(courseService.listMine(CLIENT_ID)).thenReturn(List.of());
        when(userDao.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));

        service.deleteAccount(CLIENT_ID);

        verify(clientDao).markDeleted(CLIENT_ID);
    }

    @Test
    void noSePuedeDarDeBajaConCuotasSinGenerarNiReemisionesPendientes() {
        NotGeneratedReceiptDto pending = mock(NotGeneratedReceiptDto.class);
        when(pending.clientId()).thenReturn(CLIENT_ID);
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        when(invoiceService.listByClient(CLIENT_ID)).thenReturn(List.of());
        when(invoiceService.listNotGenerated()).thenReturn(List.of(pending));

        ValidationException e = assertThrows(ValidationException.class, () -> service.deleteAccount(CLIENT_ID));

        assertEquals("client.delete.pendingReceipts", key(e));
    }

    @Test
    void noSePuedeDarDeBajaConReservasPorVenir() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(profile()));
        noPendingReceipts();
        ClientBookingDto booking = booking(BookingStatus.ACTIVE);
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of(booking));

        ValidationException e = assertThrows(ValidationException.class, () -> service.deleteAccount(CLIENT_ID));

        assertEquals("client.delete.upcomingBookings", key(e));
        verify(clientDao, never()).markDeleted(anyLong());
        verify(courseService, never()).unsubscribe(anyLong(), anyLong());
    }

    @Test
    void quienNoEsSocioNoPuedeDarseDeBaja() {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.deleteAccount(CLIENT_ID));
        verify(clientDao, never()).markDeleted(anyLong());
    }

    @Test
    void elConsentimientoDeComunicacionesSeGuardaSoloSiSeMarca() throws ApplicationException {
        NewClientDto c = newClient();
        NewClientDto conConsentimiento = new NewClientDto(c.nif(), c.name(), c.surname(), c.email(), c.birthDate(),
                c.iban(), c.password(), c.passwordConfirmation(), true, true);
        when(userDao.findByNif("12345678Z")).thenReturn(Optional.empty());
        when(userDao.create(any())).thenReturn(CLIENT_ID);
        when(userDao.getById(CLIENT_ID)).thenReturn(Optional.of(new UserDto(CLIENT_ID, "Ana", "Pérez", true)));

        service.register(conConsentimiento);
        service.register(c);

        ArgumentCaptor<MemberRegistration> member = ArgumentCaptor.forClass(MemberRegistration.class);
        verify(clientDao, org.mockito.Mockito.times(2)).insert(eq(CLIENT_ID), member.capture());
        assertTrue(member.getAllValues().get(0).acceptsCommunications());
        assertFalse(member.getAllValues().get(1).acceptsCommunications());
    }

    @Test
    void elSocioPuedeRetirarElConsentimientoDeComunicaciones() throws ApplicationException {
        when(clientDao.findProfile(CLIENT_ID)).thenReturn(Optional.of(new ClientProfileDto(CLIENT_ID, "12345678Z",
                "Ana", "Pérez", "ana@example.com", LocalDate.of(1990, 5, 1), "ES1121000418450200051336", true)));

        service.updateProfile(CLIENT_ID, new UpdateClientDto("12345678Z", "Ana", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 1), "ES1121000418450200051336", false));

        verify(clientDao).updateDetails(CLIENT_ID, LocalDate.of(1990, 5, 1), "ES1121000418450200051336", false);
    }

    @Test
    void borraElNombreYNifDeLosRecibosQueYaCumplieronElPlazoDeConservacion() {
        when(receiptDao.purgePayers(LocalDateTime.of(2020, 11, 23, 10, 0))).thenReturn(3);

        assertEquals(3, service.purgeExpiredPayerData());
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.PAYER_DATA_PURGED, null,
                AuditDetails.of("receipts", 3, "retentionYears", 6));
    }

    @Test
    void siNoHayNadaQueBorrarPorPlazoNoSeRegistraNada() {
        when(receiptDao.purgePayers(any())).thenReturn(0);

        service.purgeExpiredPayerData();

        verifyNoInteractions(auditLog);
    }
}
