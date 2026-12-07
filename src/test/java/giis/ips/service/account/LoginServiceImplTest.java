package giis.ips.service.account;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserCredentials;
import giis.ips.security.PasswordHasher;
import giis.ips.service.auditor.AuditorAccountService;
import giis.ips.service.user.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoginServiceImplTest {

    private static final String EMAIL = "ana@example.com";
    private static final long USER_ID = 5;

    private final PasswordHasher hasher = new PasswordHasher();

    @Mock
    private UserDao userDao;

    @Mock
    private AuditorAccountService auditorAccountService;

    private LoginServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LoginServiceImpl(userDao, auditorAccountService, hasher);
        when(userDao.findCredentialsByEmail(EMAIL))
                .thenReturn(Optional.of(new UserCredentials(USER_ID, hasher.hash("clave-larga"))));
        when(userDao.getRoles(USER_ID)).thenReturn(Set.of(Role.CLIENT));
    }

    private String error(String email, String password) {
        return assertThrows(ApplicationException.class, () -> service.authenticate(email, password)).getKey();
    }

    @Test
    void conElCorreoYLaContrasenaCorrectosEntra() throws ApplicationException {
        assertEquals(USER_ID, service.authenticate(EMAIL, "clave-larga"));
    }

    @Test
    void conIndependenciaDeLosRolesQueTengaEntraConLaMismaContrasena() throws ApplicationException {
        when(userDao.getRoles(USER_ID)).thenReturn(Set.of(Role.ADMIN, Role.EMPLOYEE, Role.CLIENT));

        assertEquals(USER_ID, service.authenticate(EMAIL, "clave-larga"));
    }

    @Test
    void elCorreoSeLimpiaDeEspacios() throws ApplicationException {
        assertEquals(USER_ID, service.authenticate("  " + EMAIL + " ", "clave-larga"));
    }

    @Test
    void conUnaContrasenaIncorrectaNoEntra() {
        assertEquals("client.invalidCredentials", error(EMAIL, "otra-clave"));
    }

    @Test
    void conUnCorreoSinContrasenaNoEntra() {
        assertEquals("client.invalidCredentials", error("nadie@example.com", "clave-larga"));
    }

    @Test
    void sinCorreoOSinContrasenaNoEntra() {
        assertEquals("client.invalidCredentials", error(null, "clave-larga"));
        assertEquals("client.invalidCredentials", error(EMAIL, null));
    }

    @Test
    void quienSeHaQuedadoSinNingunRolNoEntra() {
        when(userDao.getRoles(USER_ID)).thenReturn(Set.of());

        assertEquals("client.invalidCredentials", error(EMAIL, "clave-larga"));
    }

    @Test
    void unAuditorConLaCuentaCaducadaSeEntera() {
        when(userDao.getRoles(USER_ID)).thenReturn(Set.of());
        when(auditorAccountService.hasExpiredAccount(USER_ID)).thenReturn(true);

        assertEquals("auditor.expired", error(EMAIL, "clave-larga"));
    }

    @Test
    void laCaducidadSoloSeDiceAQuienSabeLaContrasena() {
        when(userDao.getRoles(USER_ID)).thenReturn(Set.of());
        when(auditorAccountService.hasExpiredAccount(USER_ID)).thenReturn(true);

        assertEquals("client.invalidCredentials", error(EMAIL, "otra-clave"));
    }

    @Test
    void siTieneOtrosRolesLaCuentaDeAuditorCaducadaNoImpideEntrar() throws ApplicationException {
        when(userDao.getRoles(USER_ID)).thenReturn(Set.of(Role.EMPLOYEE));
        when(auditorAccountService.hasExpiredAccount(USER_ID)).thenReturn(true);

        assertEquals(USER_ID, service.authenticate(EMAIL, "clave-larga"));
    }
}
