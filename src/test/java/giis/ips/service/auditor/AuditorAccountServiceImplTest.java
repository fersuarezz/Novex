package giis.ips.service.auditor;

import giis.ips.domain.exception.ApplicationException;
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
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UpdateUserDto;
import giis.ips.domain.model.user.UserIdentity;
import giis.ips.security.PasswordHasher;
import giis.ips.service.audit.AuditLog;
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
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditorAccountServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);
    private static final LocalDate NEXT_MONTH = TODAY.plusMonths(1);
    private static final long AUDITOR_ID = 40L;
    private static final String EMAIL = "elisa@auditores.es";

    @Mock
    private UserDao userDao;
    @Mock
    private AuditorAccountDao auditorAccountDao;
    @Mock
    private AuditLog auditLog;

    private final PasswordHasher passwordHasher = new PasswordHasher();
    private AuditorAccountServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-11-27T10:00:00Z"), ZoneOffset.UTC);
        service = new AuditorAccountServiceImpl(userDao, auditorAccountDao, passwordHasher,
                new AuditorPasswordGenerator(), clock, auditLog);
    }

    private static NewAuditorAccountDto account(LocalDate expiresOn) {
        return new NewAuditorAccountDto(" 45454545j ", "Elisa", "Navarro", " " + EMAIL + " ", expiresOn);
    }

    private static AuditorAccountDto current(LocalDate expiresOn, boolean hasPassword) {
        return new AuditorAccountDto(AUDITOR_ID, "45454545J", "Elisa", "Navarro", EMAIL, expiresOn, hasPassword);
    }

    private void existingUser() {
        when(userDao.findByNif("45454545J")).thenReturn(Optional.of(new UserIdentity(AUDITOR_ID, EMAIL, true)));
    }

    private String rejection(NewAuditorAccountDto account) {
        return assertThrows(ValidationException.class, () -> service.create(account)).getKey();
    }

    // ---------- Crear ----------

    @Test
    void creaElUsuarioYSuCuentaGuardandoSoloElHashDeLaContrasenaGenerada() throws ApplicationException {
        when(userDao.findByNif("45454545J")).thenReturn(Optional.empty());
        when(userDao.create(new NewUserDto("45454545J", "Elisa", "Navarro", EMAIL, true))).thenReturn(AUDITOR_ID);

        IssuedAuditorAccount issued = service.create(account(NEXT_MONTH));

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(auditorAccountDao).insert(eq(AUDITOR_ID), hash.capture(), eq(NEXT_MONTH));
        assertTrue(passwordHasher.matches(issued.password(), hash.getValue()));
        assertEquals(AuditorPasswordGenerator.LENGTH, issued.password().length());
        assertEquals(EMAIL, issued.email());
        assertEquals(NEXT_MONTH, issued.expiresOn());
        assertFalse(issued.passwordReset());
        // El registro de auditoría no se puede borrar: no lleva datos personales ni la contraseña
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.AUDITOR_ACCOUNT_CREATED, AUDITOR_ID,
                AuditDetails.of("auditorId", AUDITOR_ID, "expiresOn", NEXT_MONTH));
    }

    @Test
    void puedeCaducarHoyPeroNoAntes() throws ApplicationException {
        assertEquals("auditor.invalidExpiry", rejection(account(TODAY.minusDays(1))));
        assertEquals("auditor.invalidExpiry", rejection(account(null)));
        when(userDao.findByNif("45454545J")).thenReturn(Optional.empty());
        when(userDao.create(any())).thenReturn(AUDITOR_ID);

        assertEquals(TODAY, service.create(account(TODAY)).expiresOn());
    }

    @Test
    void exigeNombreNifYCorreoValidos() {
        assertEquals("auditor.nameRequired",
                rejection(new NewAuditorAccountDto("45454545J", " ", "Navarro", EMAIL, NEXT_MONTH)));
        assertEquals("auditor.invalidNif",
                rejection(new NewAuditorAccountDto("4545", "Elisa", "Navarro", EMAIL, NEXT_MONTH)));
        assertEquals("auditor.invalidEmail",
                rejection(new NewAuditorAccountDto("45454545J", "Elisa", "Navarro", "elisa", NEXT_MONTH)));
        verifyNoInteractions(userDao, auditorAccountDao, auditLog);
    }

    @Test
    void noAdmiteElCorreoDeOtroUsuario() {
        when(userDao.findByNif("45454545J")).thenReturn(Optional.empty());
        when(userDao.existsByEmail(EMAIL)).thenReturn(true);

        assertEquals("auditor.duplicateEmail", rejection(account(NEXT_MONTH)));
        verify(userDao, never()).create(any());
        verifyNoInteractions(auditLog);
    }

    @Test
    void conElNifDeUnaCuentaEliminadaSeRecupera() throws ApplicationException {
        existingUser();
        when(auditorAccountDao.findById(AUDITOR_ID)).thenReturn(Optional.empty());
        when(auditorAccountDao.isDeleted(AUDITOR_ID)).thenReturn(true);

        assertFalse(service.create(account(NEXT_MONTH)).passwordReset());

        verify(userDao).update(AUDITOR_ID, new UpdateUserDto("45454545J", "Elisa", "Navarro", EMAIL));
        verify(userDao).activate(AUDITOR_ID);
        verify(auditorAccountDao).restore(eq(AUDITOR_ID), any(), eq(NEXT_MONTH));
        verify(auditLog).record(eq(AuditActor.CURRENT_USER), eq(AuditAction.AUDITOR_ACCOUNT_CREATED),
                eq(AUDITOR_ID), any());
    }

    @Test
    void unaCuentaQueYaExisteNoSeVuelveACrear() {
        existingUser();
        when(auditorAccountDao.findById(AUDITOR_ID)).thenReturn(Optional.of(current(NEXT_MONTH, true)));

        assertEquals("auditor.duplicateAccount", rejection(account(NEXT_MONTH)));
        verify(userDao, never()).update(anyLong(), any());
    }

    @Test
    void noSeHaceAuditorAQuienYaEsOtraCosaEnElClub() {
        existingUser();
        when(auditorAccountDao.findById(AUDITOR_ID)).thenReturn(Optional.empty());

        assertEquals("auditor.duplicateNif", rejection(account(NEXT_MONTH)));
        verify(auditorAccountDao, never()).insert(anyLong(), any(), any());
        verify(userDao, never()).update(anyLong(), any());
    }

    @Test
    void unaCuentaEliminadaDeQuienAhoraEsSocioNoSeRecupera() {
        existingUser();
        when(auditorAccountDao.findById(AUDITOR_ID)).thenReturn(Optional.empty());
        when(auditorAccountDao.isDeleted(AUDITOR_ID)).thenReturn(true);
        when(userDao.getRoles(AUDITOR_ID)).thenReturn(Set.of(Role.CLIENT));

        assertEquals("auditor.duplicateNif", rejection(account(NEXT_MONTH)));
        verify(auditorAccountDao, never()).restore(anyLong(), any(), any());
    }

    // ---------- Editar ----------

    private static UpdateAuditorAccountDto changes(String name, String email, LocalDate expiresOn) {
        return new UpdateAuditorAccountDto("45454545J", name, "Navarro", email, expiresOn);
    }

    private void existingAccount(LocalDate expiresOn) {
        when(auditorAccountDao.findById(AUDITOR_ID)).thenReturn(Optional.of(current(expiresOn, true)));
    }

    @Test
    void editarCambiaLosDatosYAnotaSoloQueCamposCambian() throws ApplicationException {
        existingAccount(NEXT_MONTH);

        service.update(AUDITOR_ID, changes("Eli", "eli@auditores.es", NEXT_MONTH.plusDays(1)));

        verify(userDao).update(AUDITOR_ID, new UpdateUserDto("45454545J", "Eli", "Navarro", "eli@auditores.es"));
        verify(auditorAccountDao).updateExpiry(AUDITOR_ID, NEXT_MONTH.plusDays(1));
        verify(auditorAccountDao, never()).updatePassword(anyLong(), any());
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.AUDITOR_ACCOUNT_UPDATED, AUDITOR_ID,
                AuditDetails.of("auditorId", AUDITOR_ID, "changedFields", List.of("name", "email", "expiresOn"),
                        "expiresOn", NEXT_MONTH.plusDays(1)));
    }

    @Test
    void siNoCambiaNadaNoSeAnota() throws ApplicationException {
        existingAccount(NEXT_MONTH);

        service.update(AUDITOR_ID, changes("Elisa", EMAIL, NEXT_MONTH));

        verify(userDao, never()).update(anyLong(), any());
        verifyNoInteractions(auditLog);
    }

    @Test
    void unaCaducidadPasadaSeDejaComoEstaPeroNoSePoneOtraPasada() throws ApplicationException {
        existingAccount(TODAY.minusDays(3));

        service.update(AUDITOR_ID, changes("Eli", EMAIL, TODAY.minusDays(3)));

        verify(auditorAccountDao).updateExpiry(AUDITOR_ID, TODAY.minusDays(3));
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.update(AUDITOR_ID, changes("Eli", EMAIL, TODAY.minusDays(1))));
        assertEquals("auditor.invalidExpiry", e.getKey());
    }

    @Test
    void alEditarNoSeAdmiteElCorreoDeOtroUsuario() {
        existingAccount(NEXT_MONTH);
        when(userDao.existsByEmail("ana@example.com")).thenReturn(true);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.update(AUDITOR_ID, changes("Elisa", "ana@example.com", NEXT_MONTH)));
        assertEquals("auditor.duplicateEmail", e.getKey());
        verify(userDao, never()).update(anyLong(), any());
    }

    @Test
    void noSeEditaUnaCuentaQueNoExiste() {
        assertThrows(NotFoundException.class,
                () -> service.update(AUDITOR_ID, changes("Elisa", EMAIL, NEXT_MONTH)));
    }

    // ---------- Contraseña nueva ----------

    @Test
    void generaOtraContrasenaYGuardaSoloSuHash() throws ApplicationException {
        existingAccount(TODAY);

        IssuedAuditorAccount issued = service.resetPassword(AUDITOR_ID);

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(auditorAccountDao).updatePassword(eq(AUDITOR_ID), hash.capture());
        assertTrue(passwordHasher.matches(issued.password(), hash.getValue()));
        assertTrue(issued.passwordReset());
        assertEquals(TODAY, issued.expiresOn());
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.AUDITOR_PASSWORD_RESET, AUDITOR_ID,
                AuditDetails.of("auditorId", AUDITOR_ID));
    }

    @Test
    void conLaCuentaCaducadaNoSeGeneraContrasena() {
        existingAccount(TODAY.minusDays(1));

        ValidationException e = assertThrows(ValidationException.class, () -> service.resetPassword(AUDITOR_ID));
        assertEquals("auditor.expiredPassword", e.getKey());
        verify(auditorAccountDao, never()).updatePassword(anyLong(), any());
    }

    // ---------- Eliminar ----------

    @Test
    void eliminarDesactivaAlUsuarioQueSoloEraAuditor() throws ApplicationException {
        existingAccount(NEXT_MONTH);

        service.delete(AUDITOR_ID);

        verify(auditorAccountDao).delete(AUDITOR_ID);
        verify(userDao).deactivate(AUDITOR_ID);
        verify(auditLog).record(AuditActor.CURRENT_USER, AuditAction.AUDITOR_ACCOUNT_DELETED, AUDITOR_ID,
                AuditDetails.of("auditorId", AUDITOR_ID));
    }

    @Test
    void eliminarNoDesactivaAQuienTambienEsSocio() throws ApplicationException {
        existingAccount(NEXT_MONTH);
        when(userDao.getRoles(AUDITOR_ID)).thenReturn(Set.of(Role.CLIENT));

        service.delete(AUDITOR_ID);

        verify(auditorAccountDao).delete(AUDITOR_ID);
        verify(userDao, never()).deactivate(anyLong());
    }

    @Test
    void noSeEliminaUnaCuentaQueNoExiste() {
        assertThrows(NotFoundException.class, () -> service.delete(AUDITOR_ID));
        verify(auditorAccountDao, never()).delete(anyLong());
        verifyNoInteractions(auditLog);
    }

    // ---------- Iniciar sesión ----------

    private void credentials(LocalDate expiresOn) {
        when(auditorAccountDao.findCredentialsByEmail(EMAIL)).thenReturn(
                Optional.of(new AuditorCredentials(AUDITOR_ID, passwordHasher.hash("secreta123"), expiresOn)));
    }

    @Test
    void entraConSuContrasenaHastaElUltimoDiaIncluido() throws ApplicationException {
        credentials(TODAY);

        assertEquals(Optional.of(AUDITOR_ID), service.authenticate(" " + EMAIL + " ", "secreta123"));
    }

    @Test
    void conLaCuentaCaducadaNoEntra() {
        credentials(TODAY.minusDays(1));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.authenticate(EMAIL, "secreta123"));
        assertEquals("auditor.expired", e.getKey());
    }

    @Test
    void conContrasenaIncorrectaNoSeDiceNiQueExisteNiQueHaCaducado() throws ApplicationException {
        credentials(TODAY.minusDays(1));

        assertTrue(service.authenticate(EMAIL, "otra").isEmpty());
    }

    @Test
    void unCorreoQueNoEsDeAuditorDevuelveVacio() throws ApplicationException {
        when(auditorAccountDao.findCredentialsByEmail("ana@example.com")).thenReturn(Optional.empty());

        assertTrue(service.authenticate("ana@example.com", "secreta123").isEmpty());
    }
}
