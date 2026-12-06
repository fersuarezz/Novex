package giis.ips.security;

import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileSessionTest {

    @Mock
    private UserService userService;

    private ProfileSession profileSession;
    private final LoginSettings loginSettings = new LoginSettings();

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    @BeforeEach
    void setUp() {
        profileSession = new ProfileSession(userService, loginSettings);
    }

    @Test
    void sinSeleccionDevuelveElPrimerAdmin() {
        when(userService.listActiveUsers()).thenReturn(List.of(empleado, admin));
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));

        assertEquals(Optional.of(admin), profileSession.getCurrentUser());
    }

    @Test
    void sinSeleccionUnAdminQueTambienEsEmpleadoCuentaComoAdmin() {
        when(userService.listActiveUsers()).thenReturn(List.of(empleado));
        when(userService.getRoles(2)).thenReturn(Set.of(Role.ADMIN, Role.EMPLOYEE));

        assertEquals(Optional.of(empleado), profileSession.getCurrentUser());
    }

    @Test
    void trasCambiarDePerfilDevuelveElUsuarioElegido() throws NotFoundException {
        when(userService.changeToUser(2)).thenReturn(empleado);

        profileSession.changeProfileSession(2);

        assertEquals(Optional.of(empleado), profileSession.getCurrentUser());
    }

    @Test
    void siElUsuarioGuardadoYaNoExisteVuelveAlAdmin() throws NotFoundException {
        when(userService.changeToUser(2))
                .thenReturn(empleado)
                .thenThrow(new NotFoundException("user.notFound"));
        when(userService.listActiveUsers()).thenReturn(List.of(empleado, admin));
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));

        profileSession.changeProfileSession(2);

        assertEquals(Optional.of(admin), profileSession.getCurrentUser());
    }

    @Test
    void cambiarAUnIdInexistenteLanzaExcepcionYNoCambiaLaSeleccion() throws NotFoundException {
        when(userService.changeToUser(99)).thenThrow(new NotFoundException("user.notFound"));
        when(userService.listActiveUsers()).thenReturn(List.of(admin));
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));

        assertThrows(NotFoundException.class, () -> profileSession.changeProfileSession(99));
        assertEquals(Optional.of(admin), profileSession.getCurrentUser());
    }

    @Test
    void sinNingunAdminActivoDevuelveVacio() {
        when(userService.listActiveUsers()).thenReturn(List.of(empleado));
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));

        assertTrue(profileSession.getCurrentUser().isEmpty());
    }

    @Test
    void getCurrentRolesDevuelveTodosLosRolesDelUsuarioElegido() throws NotFoundException {
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE, Role.CLIENT));

        profileSession.changeProfileSession(2);

        assertEquals(Set.of(Role.EMPLOYEE, Role.CLIENT), profileSession.getCurrentRoles());
    }

    @Test
    void getCurrentRolesSinUsuarioDevuelveVacio() {
        when(userService.listActiveUsers()).thenReturn(List.of());

        assertTrue(profileSession.getCurrentRoles().isEmpty());
    }

    // ---------- Inicio de sesión exigido ----------

    @Test
    void conElInicioDeSesionExigidoSinHaberEntradoNoHayUsuarioNiRoles() {
        loginSettings.setMode(LoginMode.LOGIN);

        assertTrue(profileSession.getCurrentUser().isEmpty());
        assertTrue(profileSession.getCurrentRoles().isEmpty());
        assertFalse(profileSession.isAuthenticated());
    }

    @Test
    void conElInicioDeSesionExigidoElDesplegableNoValeComoEntrar() throws NotFoundException {
        loginSettings.setMode(LoginMode.LOGIN);
        when(userService.changeToUser(2)).thenReturn(empleado);

        profileSession.changeProfileSession(2);

        assertFalse(profileSession.isAuthenticated());
    }

    @Test
    void entrarDaTodosLosRolesDelUsuario() throws NotFoundException {
        loginSettings.setMode(LoginMode.LOGIN);
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.ADMIN, Role.EMPLOYEE, Role.CLIENT));

        profileSession.login(2);

        assertEquals(Optional.of(empleado), profileSession.getCurrentUser());
        assertEquals(Set.of(Role.ADMIN, Role.EMPLOYEE, Role.CLIENT), profileSession.getCurrentRoles());
    }

    @Test
    void siSeQuedaSinNingunRolSeSale() throws NotFoundException {
        loginSettings.setMode(LoginMode.LOGIN);
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.CLIENT), Set.of());
        profileSession.login(2);
        assertTrue(profileSession.isAuthenticated());

        assertFalse(profileSession.isAuthenticated());
        assertTrue(profileSession.getCurrentRoles().isEmpty());
    }

    @Test
    void salirQuitaElUsuario() throws NotFoundException {
        loginSettings.setMode(LoginMode.LOGIN);
        when(userService.changeToUser(2)).thenReturn(empleado);
        profileSession.login(2);

        profileSession.logout();

        assertFalse(profileSession.isAuthenticated());
    }

    @Test
    void conElDesplegableCambiarDePerfilRestableceTodosLosRoles() throws NotFoundException {
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE, Role.CLIENT));
        profileSession.login(2);

        profileSession.changeProfileSession(2);

        assertEquals(Set.of(Role.EMPLOYEE, Role.CLIENT), profileSession.getCurrentRoles());
    }

    @Test
    void siLaCuentaDeAuditorCaducaConLaSesionAbiertaSeSale() throws NotFoundException {
        loginSettings.setMode(LoginMode.LOGIN);
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.AUDITOR), Set.of());
        profileSession.login(2);
        assertTrue(profileSession.isAuthenticated());

        assertFalse(profileSession.isAuthenticated());
        assertTrue(profileSession.getCurrentRoles().isEmpty());
    }

    @Test
    void siCaducaLaCuentaDeAuditorConservaLosDemasRoles() throws NotFoundException {
        loginSettings.setMode(LoginMode.LOGIN);
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(
                Set.of(Role.AUDITOR, Role.CLIENT), Set.of(Role.AUDITOR, Role.CLIENT), Set.of(Role.CLIENT));
        profileSession.login(2);
        assertEquals(Set.of(Role.AUDITOR, Role.CLIENT), profileSession.getCurrentRoles());

        assertEquals(Set.of(Role.CLIENT), profileSession.getCurrentRoles());
    }
}
