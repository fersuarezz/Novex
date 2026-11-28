package giis.ips.controller.auditor;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.auditor.IssuedAuditorAccount;
import giis.ips.domain.model.auditor.NewAuditorAccountDto;
import giis.ips.domain.model.auditor.UpdateAuditorAccountDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.auditor.AuditorAccountService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {AuditorAccountController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class,
        ClockConfig.class})
class AuditorAccountControllerTest {

    private static final UserDto ADMIN = new UserDto(1, "Laura", "García López", true);
    private static final LocalDate EXPIRY = LocalDate.of(2099, 1, 31);
    private static final NewAuditorAccountDto ACCOUNT =
            new NewAuditorAccountDto("45454545J", "Elisa", "Navarro", "elisa@auditores.es", EXPIRY);

    private static final UpdateAuditorAccountDto CHANGES =
            new UpdateAuditorAccountDto("45454545J", "Elisa", "Navarro", "elisa@auditores.es", EXPIRY);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuditorAccountService auditorAccountService;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(ADMIN));
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
    }

    private static MockHttpServletRequestBuilder alta() {
        return datos(post("/auditors"));
    }

    private static MockHttpServletRequestBuilder datos(MockHttpServletRequestBuilder request) {
        return request.header("Accept-Language", "es")
                .param("nif", "45454545J").param("name", "Elisa").param("surname", "Navarro")
                .param("email", "elisa@auditores.es").param("expiresOn", "2099-01-31");
    }

    @Test
    void elAdministradorVeLasCuentas() throws Exception {
        mockMvc.perform(get("/auditors"))
                .andExpect(status().isOk())
                .andExpect(view().name("auditors/index"))
                .andExpect(model().attributeExists("accounts", "today", "form"))
                .andExpect(model().attributeDoesNotExist("formId", "formError"));
    }

    @Test
    void alCrearLaCuentaSeEnsenaUnaVezEnLaListaConSuContrasena() throws Exception {
        IssuedAuditorAccount issued = new IssuedAuditorAccount("Elisa", "Navarro", "elisa@auditores.es",
                "clave-generada", EXPIRY, false);
        when(auditorAccountService.create(ACCOUNT)).thenReturn(issued);

        mockMvc.perform(alta())
                .andExpect(redirectedUrl("/auditors"))
                .andExpect(flash().attribute("issued", issued));
    }

    @Test
    void siNoSePuedeCrearSeVuelveALaVentanaConLoEscrito() throws Exception {
        when(auditorAccountService.create(ACCOUNT)).thenThrow(new ValidationException("auditor.duplicateAccount"));

        mockMvc.perform(alta())
                .andExpect(status().isOk())
                .andExpect(view().name("auditors/index"))
                .andExpect(model().attribute("form", ACCOUNT))
                .andExpect(model().attribute("formError",
                        "Ya hay una cuenta de auditor con ese NIF: edítala en lugar de crear otra"));
    }

    @Test
    void alEditarSeGuardanLosCambios() throws Exception {
        mockMvc.perform(datos(post("/auditors/38")))
                .andExpect(redirectedUrl("/auditors"))
                .andExpect(flash().attribute("ok", "Cuenta actualizada"));

        verify(auditorAccountService).update(38, CHANGES);
    }

    @Test
    void siNoSePuedeEditarSeVuelveALaVentanaDeEsaCuenta() throws Exception {
        doThrow(new ValidationException("auditor.duplicateEmail"))
                .when(auditorAccountService).update(38, CHANGES);

        mockMvc.perform(datos(post("/auditors/38")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formId", 38L))
                .andExpect(model().attribute("form", ACCOUNT))
                .andExpect(model().attributeExists("formError"));
    }

    @Test
    void siLaCuentaYaNoExisteSeAvisaEnLaLista() throws Exception {
        doThrow(new NotFoundException("auditor.notFound"))
                .when(auditorAccountService).update(38, CHANGES);

        mockMvc.perform(datos(post("/auditors/38")))
                .andExpect(redirectedUrl("/auditors"))
                .andExpect(flash().attribute("error", "La cuenta de auditor ya no existe"));
    }

    @Test
    void laContrasenaNuevaSeEnsenaUnaVez() throws Exception {
        IssuedAuditorAccount issued = new IssuedAuditorAccount("Elisa", "Navarro", "elisa@auditores.es",
                "clave-nueva", EXPIRY, true);
        when(auditorAccountService.resetPassword(38)).thenReturn(issued);

        mockMvc.perform(post("/auditors/38/password"))
                .andExpect(redirectedUrl("/auditors"))
                .andExpect(flash().attribute("issued", issued));
    }

    @Test
    void eliminarVuelveALaListaConElAviso() throws Exception {
        mockMvc.perform(post("/auditors/38/delete").header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/auditors"))
                .andExpect(flash().attribute("ok", "Cuenta eliminada"));

        verify(auditorAccountService).delete(38);
    }

    @Test
    void quienNoEsAdministradorNoPuedeGestionarCuentas() throws Exception {
        when(userService.getRoles(1)).thenReturn(Set.of(Role.AUDITOR));

        mockMvc.perform(alta()).andExpect(status().isForbidden());
        mockMvc.perform(datos(post("/auditors/38"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/auditors/38/password")).andExpect(status().isForbidden());
        mockMvc.perform(post("/auditors/38/delete")).andExpect(status().isForbidden());

        verifyNoInteractions(auditorAccountService);
    }
}
