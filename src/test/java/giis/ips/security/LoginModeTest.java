package giis.ips.security;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.account.AccountController;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.account.LoginService;
import giis.ips.service.client.ClientService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Con el inicio de sesión exigido (herramienta de desarrollo), nadie usa la aplicación sin entrar, entrar da solo el
 * rol de socio y ya no se cambia de usuario con el desplegable.
 */
@WebMvcTest(controllers = {AccountController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class,
        ClockConfig.class, LoginModeTest.ProtectedController.class})
class LoginModeTest {

    @RestController
    static class ProtectedController {

        @RequiresRole(Role.ADMIN)
        @GetMapping("/admin-only")
        String adminOnly() {
            return "ok";
        }

        @RequiresRole(Role.CLIENT)
        @GetMapping("/client-only")
        String clientOnly() {
            return "ok";
        }

        @GetMapping("/api/anything")
        String api() {
            return "ok";
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoginSettings loginSettings;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ClientService clientService;

    @MockitoBean
    private LoginService loginService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    // Es socia y además administradora
    private final UserDto socia = new UserDto(3, "Ana", "Pérez", true);

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, socia));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(3)).thenReturn(socia);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT, Role.ADMIN));
        // Ana es socia y además administradora; Laura solo es administradora
        when(loginService.authenticate("ana@example.com", "secreta123")).thenReturn(3L);
        when(loginService.authenticate("ana@example.com", "mala"))
                .thenThrow(new ValidationException("client.invalidCredentials"));
        when(loginService.authenticate("laura@example.com", "clave-personal")).thenReturn(1L);
        loginSettings.setMode(LoginMode.LOGIN);
    }

    @AfterEach
    void tearDown() {
        loginSettings.setMode(LoginMode.DROPDOWN);
    }

    private MockHttpSession sesionIniciada() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").param("email", "ana@example.com").param("password", "secreta123")
                        .session(session))
                .andExpect(redirectedUrl("/home"));
        return session;
    }

    @Test
    void sinHaberEntradoLasPaginasLlevanAlInicioDeSesion() throws Exception {
        mockMvc.perform(get("/client-only"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void sinHaberEntradoLaApiResponde401() throws Exception {
        mockMvc.perform(get("/api/anything"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elInicioDeSesionYElRegistroSonPublicos() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/login"));
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/register"));
    }

    @Test
    void conUnaContrasenaIncorrectaSeVuelveAlFormularioConElError() throws Exception {
        mockMvc.perform(post("/login").param("email", "ana@example.com").param("password", "mala")
                        .header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/login"))
                .andExpect(model().attribute("error", "Correo o contraseña incorrectos"))
                .andExpect(model().attribute("email", "ana@example.com"));
    }

    @Test
    void trasEntrarSeUsaLaAplicacionComoSocio() throws Exception {
        MockHttpSession session = sesionIniciada();

        mockMvc.perform(get("/client-only").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void elPersonalEntraConSuCorreoYSuContrasenaComoPersonal() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").param("email", "laura@example.com").param("password", "clave-personal")
                        .session(session))
                .andExpect(redirectedUrl("/home"));

        mockMvc.perform(get("/admin-only").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/client-only").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void elPersonalEntraConSuCorreoYSuContrasena() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").param("email", "laura@example.com").param("password", "clave-personal")
                        .session(session))
                .andExpect(redirectedUrl("/home"));

        mockMvc.perform(get("/admin-only").session(session))
                .andExpect(status().isOk());
        // Solo es administradora: entra con los roles que tiene, y no con otros
        mockMvc.perform(get("/client-only").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void quienEsSocioYAdministradorEntraConLosDosRoles() throws Exception {
        MockHttpSession session = sesionIniciada();

        mockMvc.perform(get("/admin-only").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/client-only").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void conElInicioDeSesionExigidoNoSeCambiaDeUsuarioConElDesplegable() throws Exception {
        // Laura solo es administradora: no puede hacerse pasar por Ana, que también es socia
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/login").param("email", "laura@example.com").param("password", "clave-personal")
                        .session(session))
                .andExpect(redirectedUrl("/home"));

        mockMvc.perform(post("/profile/change").param("userId", "3").session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/client-only").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void salirCierraLaSesion() throws Exception {
        MockHttpSession session = sesionIniciada();

        mockMvc.perform(post("/logout").session(session))
                .andExpect(redirectedUrl("/login"));
        mockMvc.perform(get("/client-only").session(session))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void conElDesplegableNoHaceFaltaEntrar() throws Exception {
        loginSettings.setMode(LoginMode.DROPDOWN);

        mockMvc.perform(get("/admin-only"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/profile/change").param("userId", "3"))
                .andExpect(redirectedUrl("/home"));
    }

    @Test
    void unaSesionDeSocioConUnUsuarioQueYaNoExisteVuelveAlInicioDeSesion() throws Exception {
        MockHttpSession session = sesionIniciada();
        when(userService.changeToUser(3)).thenThrow(new NotFoundException("user.notFound"));

        mockMvc.perform(get("/client-only").session(session))
                .andExpect(redirectedUrl("/login"));
    }
}
