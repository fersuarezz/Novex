package giis.ips.controller.facility;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.pool.NewPoolMeasurementDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {FacilityRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
class FacilityRestControllerTest {

    private static final String MEDICION_VALIDA = """
            {"ph": 7.40, "freeChlorine": 1.20, "alcalinity": 105, "cyanuricAcid": 40, "calciumHardness": 250}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FacilityService facilityService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto usuario = new UserDto(8, "Sergio", "Ramos", true);

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, usuario));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.changeToUser(8)).thenReturn(usuario);
        when(userService.getRoles(8)).thenReturn(Set.of(Role.CLIENT));
    }

    @Test
    void unEmpleadoRegistraLaMedicionConSuUsuario() throws Exception {
        mockMvc.perform(medicion(MEDICION_VALIDA).session(sesionDe(2)).header("Accept-Language", "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Medición registrada correctamente"));

        verify(facilityService).registerMeasurement(1, 2, new NewPoolMeasurementDto(
                new BigDecimal("7.40"), new BigDecimal("1.20"), new BigDecimal("105"),
                new BigDecimal("40"), new BigDecimal("250")));
    }

    @Test
    void siLaMedicionAbreUnTicketLaRespuestaLoNotifica() throws Exception {
        when(facilityService.registerMeasurement(eq(1L), anyLong(), any())).thenReturn(Optional.of(7L));

        mockMvc.perform(medicion(MEDICION_VALIDA).session(sesionDe(2)).header("Accept-Language", "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Medición registrada correctamente"))
                .andExpect(jsonPath("$.ticket").value("Se ha abierto la incidencia #7 por valores fuera de rango"));
    }

    @Test
    void unUsuarioNoPuedeRegistrarMediciones() throws Exception {
        mockMvc.perform(medicion(MEDICION_VALIDA).session(sesionDe(8)))
                .andExpect(status().isForbidden());

        verify(facilityService, never()).registerMeasurement(anyLong(), anyLong(), any());
    }

    @Test
    void unEmpleadoDeOtroEquipoRecibe403() throws Exception {
        doThrow(new ForbiddenException("measurement.notTeamMember"))
                .when(facilityService).registerMeasurement(eq(1L), eq(2L), any());

        mockMvc.perform(medicion(MEDICION_VALIDA).session(sesionDe(2)).header("Accept-Language", "es"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail")
                        .value("Solo los empleados del equipo asignado a la piscina pueden registrar mediciones"));
    }

    @Test
    void faltanCamposDevuelve400SinLlamarAlServicio() throws Exception {
        mockMvc.perform(medicion("{\"ph\": 7.4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());

        verify(facilityService, never()).registerMeasurement(anyLong(), anyLong(), any());
    }

    @Test
    void unErrorDeValidacionDevuelve400ConElMensaje() throws Exception {
        doThrow(new ValidationException("measurement.invalidPh"))
                .when(facilityService).registerMeasurement(eq(1L), anyLong(), any());

        mockMvc.perform(medicion(MEDICION_VALIDA).header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El pH debe estar entre 0 y 14"));
    }

    @Test
    void unaInstalacionQueNoEsPiscinaDevuelve400() throws Exception {
        doThrow(new ApplicationException("facility.notPool"))
                .when(facilityService).registerMeasurement(eq(5L), anyLong(), any());

        mockMvc.perform(post("/api/facilities/5/measurements")
                        .contentType(MediaType.APPLICATION_JSON).content(MEDICION_VALIDA)
                        .header("Accept-Language", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La instalación no es una piscina"));
    }

    @Test
    void unaInstalacionInexistenteDevuelve404() throws Exception {
        doThrow(new NotFoundException("facility.notFound"))
                .when(facilityService).registerMeasurement(eq(99L), anyLong(), any());

        mockMvc.perform(post("/api/facilities/99/measurements")
                        .contentType(MediaType.APPLICATION_JSON).content(MEDICION_VALIDA))
                .andExpect(status().isNotFound());
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session))
                .andExpect(status().is3xxRedirection());
        return session;
    }

    private MockHttpServletRequestBuilder medicion(String json) {
        return post("/api/facilities/1/measurements")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }
}
