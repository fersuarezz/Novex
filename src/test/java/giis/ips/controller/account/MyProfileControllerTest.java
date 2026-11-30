package giis.ips.controller.account;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.client.ClientProfileDto;
import giis.ips.domain.model.client.UpdateClientDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.client.ClientDataReportService;
import giis.ips.service.client.ClientService;
import giis.ips.service.client.ProfileReportRenderer;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {MyProfileController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class,
        ClockConfig.class})
class MyProfileControllerTest {

    private static final long CLIENT_ID = 7L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private ClientService clientService;

    @MockitoBean
    private ClientDataReportService reportService;

    @MockitoBean
    private ProfileReportRenderer reportRenderer;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto socia = new UserDto(CLIENT_ID, "Ana", "Pérez", true);
    private final ClientProfileDto profile = new ClientProfileDto(CLIENT_ID, "12345678Z", "Ana", "Pérez",
            "ana@example.com", LocalDate.of(1990, 5, 1), "ES1121000418450200051336", false);

    private MockHttpSession sesionSocia;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, socia));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(CLIENT_ID)).thenReturn(socia);
        when(userService.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));
        when(clientService.getProfile(CLIENT_ID)).thenReturn(profile);

        sesionSocia = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(CLIENT_ID)).session(sesionSocia));
    }

    @Test
    void miPerfilMuestraLosDatosDelSocio() throws Exception {
        mockMvc.perform(get("/my-profile").session(sesionSocia))
                .andExpect(status().isOk())
                .andExpect(view().name("account/profile"))
                .andExpect(model().attribute("profile", profile))
                .andExpect(model().attributeExists("today"))
                .andExpect(model().attribute("invoiceRetentionYears", 6));
    }

    @Test
    void descargarMisDatosDevuelveUnPdf() throws Exception {
        giis.ips.domain.model.client.ClientDataReport report = new giis.ips.domain.model.client.ClientDataReport(profile,
                List.of(), List.of(), List.of(), List.of());
        when(reportService.getReport(CLIENT_ID)).thenReturn(report);
        when(reportRenderer.render(org.mockito.ArgumentMatchers.eq(report), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new byte[] {1, 2, 3});

        mockMvc.perform(get("/my-profile/report").session(sesionSocia))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .contentType("application/pdf"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Disposition", org.hamcrest.Matchers.containsString("mis-datos.pdf")));
    }

    @Test
    void quienNoEsSocioNoPuedeVerMiPerfil() throws Exception {
        mockMvc.perform(get("/my-profile"))
                .andExpect(status().isForbidden());
    }

    @Test
    void modificarLosDatosLosGuardaYVuelveAlPerfil() throws Exception {
        mockMvc.perform(post("/my-profile").session(sesionSocia).header("Accept-Language", "es")
                        .param("nif", "12345678Z").param("name", "Ana María").param("surname", "Pérez")
                        .param("email", "ana@example.com").param("birthDate", "1990-05-01")
                        .param("iban", "ES1121000418450200051336"))
                .andExpect(redirectedUrl("/my-profile"))
                .andExpect(flash().attribute("mensajeOk", "Tus datos se han guardado correctamente"));

        verify(clientService).updateProfile(CLIENT_ID, new UpdateClientDto("12345678Z", "Ana María", "Pérez",
                "ana@example.com", LocalDate.of(1990, 5, 1), "ES1121000418450200051336", false));
    }

    @Test
    void elSocioPuedeMarcarOQuitarElConsentimientoDeComunicaciones() throws Exception {
        mockMvc.perform(post("/my-profile").session(sesionSocia)
                        .param("nif", "12345678Z").param("name", "Ana").param("surname", "Pérez")
                        .param("email", "ana@example.com").param("birthDate", "1990-05-01")
                        .param("iban", "ES1121000418450200051336").param("acceptsCommunications", "true"))
                .andExpect(redirectedUrl("/my-profile"));

        verify(clientService).updateProfile(CLIENT_ID, new UpdateClientDto("12345678Z", "Ana", "Pérez",
                "ana@example.com", LocalDate.of(1990, 5, 1), "ES1121000418450200051336", true));
    }

    @Test
    void siNoSePuedenGuardarSeMuestraElErrorConLoEscrito() throws Exception {
        doThrow(new ValidationException("client.invalidIban")).when(clientService).updateProfile(
                CLIENT_ID, new UpdateClientDto("12345678Z", "Ana", "Pérez", "ana@example.com",
                        LocalDate.of(1990, 5, 1), "xx", false));

        mockMvc.perform(post("/my-profile").session(sesionSocia).header("Accept-Language", "es")
                        .param("nif", "12345678Z").param("name", "Ana").param("surname", "Pérez")
                        .param("email", "ana@example.com").param("birthDate", "1990-05-01").param("iban", "xx"))
                .andExpect(status().isOk())
                .andExpect(view().name("account/profile"))
                .andExpect(model().attribute("error", "El IBAN no es válido"))
                .andExpect(model().attribute("profile", new ClientProfileDto(CLIENT_ID, "12345678Z", "Ana", "Pérez",
                        "ana@example.com", LocalDate.of(1990, 5, 1), "xx", false)));
    }

    @Test
    void darseDeBajaCierraLaSesionYLlevaAlInicioDeSesion() throws Exception {
        mockMvc.perform(post("/my-profile/delete").session(sesionSocia).header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("mensajeOk", "Tu cuenta se ha eliminado y tus datos personales se han borrado"));

        verify(clientService).deleteAccount(CLIENT_ID);
        // La sesión ya no es la del socio
        mockMvc.perform(get("/my-profile").session(sesionSocia))
                .andExpect(status().isForbidden());
    }

    @Test
    void siNoPuedeDarseDeBajaSeQuedaEnSuPerfilConElMotivo() throws Exception {
        doThrow(new ValidationException("client.delete.pendingReceipts")).when(clientService).deleteAccount(CLIENT_ID);

        mockMvc.perform(post("/my-profile/delete").session(sesionSocia).header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/my-profile"))
                .andExpect(flash().attribute("mensajeError",
                        "No puedes darte de baja mientras tengas recibos pendientes de cobro"));

        // Sigue siendo ella
        mockMvc.perform(get("/my-profile").session(sesionSocia))
                .andExpect(status().isOk());
    }
}
