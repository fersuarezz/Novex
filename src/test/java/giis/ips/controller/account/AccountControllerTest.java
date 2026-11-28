package giis.ips.controller.account;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.client.NewClientDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.auditor.AuditorAccountService;
import giis.ips.service.client.ClientService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {AccountController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class,
        ClockConfig.class})
class AccountControllerTest {

    private static final UserDto ANA = new UserDto(7, "Ana", "Pérez", true);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ClientService clientService;

    @MockitoBean
    private AuditorAccountService auditorAccountService;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(ANA));
        when(userService.changeToUser(7)).thenReturn(ANA);
        when(userService.getRoles(7)).thenReturn(Set.of(Role.CLIENT));
    }

    private MockHttpServletRequestBuilder registro(MockHttpSession session) {
        return post("/register").session(session)
                .header("Accept-Language", "es")
                .param("nif", "12345678Z").param("name", "Ana").param("surname", "Pérez")
                .param("email", "ana@example.com").param("birthDate", "1990-05-01")
                .param("iban", "ES1121000418450200051336")
                .param("password", "secreta123").param("passwordConfirmation", "secreta123")
                .param("acceptedTerms", "on");
    }

    @Test
    void elFormularioDeRegistroSePuedePedir() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/register"))
                .andExpect(model().attributeExists("today"))
                .andExpect(model().attribute("invoiceRetentionYears", 6));
    }

    @Test
    void registrarseCreaLaCuentaEntraYLlevaAlPerfil() throws Exception {
        when(clientService.register(any())).thenReturn(ANA);
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(registro(session))
                .andExpect(redirectedUrl("/my-profile"))
                .andExpect(flash().attribute("mensajeOk", "Tu cuenta de socio se ha creado correctamente"));

        verify(clientService).register(new NewClientDto("12345678Z", "Ana", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 1), "ES1121000418450200051336", "secreta123", "secreta123", true));
    }

    @Test
    void sinMarcarLosTerminosSeLlegaComoNoAceptados() throws Exception {
        when(clientService.register(any())).thenThrow(new ValidationException("client.termsNotAccepted"));

        mockMvc.perform(post("/register").header("Accept-Language", "es")
                        .param("nif", "12345678Z").param("name", "Ana").param("surname", "Pérez")
                        .param("email", "ana@example.com").param("birthDate", "1990-05-01")
                        .param("iban", "ES1121000418450200051336")
                        .param("password", "secreta123").param("passwordConfirmation", "secreta123"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/register"))
                .andExpect(model().attribute("error", "Debes aceptar los términos y condiciones"));

        verify(clientService).register(new NewClientDto("12345678Z", "Ana", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 1), "ES1121000418450200051336", "secreta123", "secreta123", false));
    }

    @Test
    void siElRegistroFallaSeVuelveAlFormularioConLoEscritoMenosLasContrasenas() throws Exception {
        when(clientService.register(any())).thenThrow(new ValidationException("client.duplicateEmail"));

        mockMvc.perform(registro(new MockHttpSession()))
                .andExpect(status().isOk())
                .andExpect(view().name("account/register"))
                .andExpect(model().attribute("error", "Ya existe un usuario con el mismo correo electrónico"))
                .andExpect(model().attribute("name", "Ana"))
                .andExpect(model().attribute("email", "ana@example.com"))
                .andExpect(model().attribute("birthDate", LocalDate.of(1990, 5, 1)))
                .andExpect(model().attributeDoesNotExist("password", "passwordConfirmation"));
    }

    @Test
    void laCasillaDeComunicacionesEsOpcionalYSoloSeGuardaSiSeMarca() throws Exception {
        when(clientService.register(any())).thenReturn(ANA);

        mockMvc.perform(registro(new MockHttpSession()).param("acceptedCommunications", "on"))
                .andExpect(redirectedUrl("/my-profile"));

        verify(clientService).register(new NewClientDto("12345678Z", "Ana", "Pérez", "ana@example.com",
                LocalDate.of(1990, 5, 1), "ES1121000418450200051336", "secreta123", "secreta123", true, true));
    }

    @Test
    void entrarConCorreoYContrasenaLlevaAlInicio() throws Exception {
        when(clientService.authenticate("ana@example.com", "secreta123")).thenReturn(ANA);

        mockMvc.perform(post("/login").param("email", "ana@example.com").param("password", "secreta123"))
                .andExpect(redirectedUrl("/home"));
    }

    @Test
    void conUnaCuentaDeAuditorSeEntraComoAuditorSinMirarSiEsSocio() throws Exception {
        when(auditorAccountService.authenticate("elisa@auditores.es", "clave")).thenReturn(Optional.of(7L));
        when(userService.getRoles(7)).thenReturn(Set.of(Role.AUDITOR));
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/login").session(session)
                        .param("email", "elisa@auditores.es").param("password", "clave"))
                .andExpect(redirectedUrl("/home"));

        verify(clientService, never()).authenticate(any(), any());
    }

    @Test
    void conLaCuentaDeAuditorCaducadaSeAvisaYNoSeEntra() throws Exception {
        when(auditorAccountService.authenticate("elisa@auditores.es", "clave"))
                .thenThrow(new ValidationException("auditor.expired"));

        mockMvc.perform(post("/login").header("Accept-Language", "es")
                        .param("email", "elisa@auditores.es").param("password", "clave"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/login"))
                .andExpect(model().attribute("error", "La cuenta ha caducado. Pide una nueva al club"));
    }
}
