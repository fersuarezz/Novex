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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileSessionTest {

    @Mock
    private UserService userService;

    private ProfileSession profileSession;

    private final UserDto admin = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", Role.EMPLOYEE, true);

    @BeforeEach
    void setUp() {
        profileSession = new ProfileSession(userService);
    }

    @Test
    void sinSeleccionDevuelveElPrimerAdmin() {
        when(userService.listActiveUsers()).thenReturn(List.of(empleado, admin));

        assertEquals(Optional.of(admin), profileSession.getCurrentUser());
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

        profileSession.changeProfileSession(2);

        assertEquals(Optional.of(admin), profileSession.getCurrentUser());
    }

    @Test
    void cambiarAUnIdInexistenteLanzaExcepcionYNoCambiaLaSeleccion() throws NotFoundException {
        when(userService.changeToUser(99)).thenThrow(new NotFoundException("user.notFound"));
        when(userService.listActiveUsers()).thenReturn(List.of(admin));

        assertThrows(NotFoundException.class, () -> profileSession.changeProfileSession(99));
        assertEquals(Optional.of(admin), profileSession.getCurrentUser());
    }

    @Test
    void sinNingunAdminActivoDevuelveVacio() {
        when(userService.listActiveUsers()).thenReturn(List.of(empleado));

        assertTrue(profileSession.getCurrentUser().isEmpty());
    }
}
