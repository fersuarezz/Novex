package giis.ips.controller.absence;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.absence.AbsenceRequestResult;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.absence.NewAbsenceRequestDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.absence.AbsenceRequestService;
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
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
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

@WebMvcTest(controllers = {AbsenceRequestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class AbsenceRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AbsenceRequestService absenceRequestService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    // Sin cambiar de perfil, la sesion es la del primer administrador
    private MockHttpSession sesionEmpleado;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));

        sesionEmpleado = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(sesionEmpleado))
                .andExpect(status().is3xxRedirection());
    }

    // --- Pagina del empleado ---

    @Test
    void elEmpleadoVeSusSolicitudesSuSaldoYElFormulario() throws Exception {
        mockMvc.perform(get("/absencerequest").session(sesionEmpleado))
                .andExpect(status().isOk())
                .andExpect(view().name("absencerequest/index"))
                .andExpect(model().attribute("tipos", AbsenceType.values()))
                .andExpect(model().attributeExists("requests", "balances"));

        verify(absenceRequestService).listMine(2L);
    }

    @Test
    void elAdminNoPuedeSolicitarAusencias() throws Exception {
        mockMvc.perform(get("/absencerequest")).andExpect(status().isForbidden());
        mockMvc.perform(solicitudValida()).andExpect(status().isForbidden());

        verify(absenceRequestService, never()).createAbsenceRequest(any());
    }

    // --- Crear ---

    @Test
    void solicitudPendienteRedirigeConAviso() throws Exception {
        NewAbsenceRequestDto esperada = new NewAbsenceRequestDto(
                AbsenceType.VACATION, LocalDate.of(2026, 10, 19), LocalDate.of(2026, 10, 23), 2L);
        when(absenceRequestService.createAbsenceRequest(esperada))
                .thenReturn(new AbsenceRequestResult(7L, AbsenceStatus.PENDING, null));

        mockMvc.perform(solicitudValida().session(sesionEmpleado).header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest"))
                .andExpect(flash().attribute("mensajeOk",
                        "Solicitud enviada correctamente, queda pendiente de aprobación"));

        verify(absenceRequestService).createAbsenceRequest(esperada);
    }

    @Test
    void solicitudRechazadaRedirigeConElMotivo() throws Exception {
        when(absenceRequestService.createAbsenceRequest(any()))
                .thenReturn(new AbsenceRequestResult(8L, AbsenceStatus.REJECTED, "absencerequest.noCoverage"));

        mockMvc.perform(solicitudValida().session(sesionEmpleado))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest"))
                .andExpect(flash().attribute("errorKey", "error.absencerequest.noCoverage"))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    void sinRellenarLosDatosSeVuelveALaPaginaSinLlamarAlServicio() throws Exception {
        mockMvc.perform(post("/absencerequest").session(sesionEmpleado))
                .andExpect(status().isOk())
                .andExpect(view().name("absencerequest/index"))
                .andExpect(model().attribute("errorKey", "absencerequest.form.invalid"))
                .andExpect(model().attributeExists("requests", "balances"));

        verify(absenceRequestService, never()).createAbsenceRequest(any());
    }

    @Test
    void siFallaLaReglaDeNegocioSeVuelveALaPaginaConLaClaveDelError() throws Exception {
        when(absenceRequestService.createAbsenceRequest(any()))
                .thenThrow(new ApplicationException("absencerequest.invalidDates"));

        mockMvc.perform(solicitudValida().session(sesionEmpleado))
                .andExpect(status().isOk())
                .andExpect(view().name("absencerequest/index"))
                .andExpect(model().attribute("errorKey", "error.absencerequest.invalidDates"))
                .andExpect(model().attributeExists("absence", "requests", "balances"));
    }

    // --- Cancelar ---

    @Test
    void cancelarRedirigeConAviso() throws Exception {
        mockMvc.perform(post("/absencerequest/7/cancel").session(sesionEmpleado).header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest"))
                .andExpect(flash().attribute("mensajeOk", "Solicitud cancelada"));

        verify(absenceRequestService).cancel(7L, 2L);
    }

    @Test
    void siNoSePuedeCancelarRedirigeConLaClaveDelError() throws Exception {
        doThrow(new ApplicationException("absencerequest.cannotCancel"))
                .when(absenceRequestService).cancel(7L, 2L);

        mockMvc.perform(post("/absencerequest/7/cancel").session(sesionEmpleado))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest"))
                .andExpect(flash().attribute("errorKey", "error.absencerequest.cannotCancel"));
    }

    @Test
    void elAdminNoPuedeCancelarSolicitudes() throws Exception {
        mockMvc.perform(post("/absencerequest/7/cancel")).andExpect(status().isForbidden());

        verify(absenceRequestService, never()).cancel(anyLong(), anyLong());
    }

    // --- Administrador ---

    @Test
    void elAdminVeLasSolicitudesPendientes() throws Exception {
        mockMvc.perform(get("/absencerequest/pending"))
                .andExpect(status().isOk())
                .andExpect(view().name("absencerequest/pending"))
                .andExpect(model().attributeExists("pending"));

        verify(absenceRequestService).listPending();
    }

    @Test
    void elEmpleadoNoPuedeUsarLasRutasDelAdmin() throws Exception {
        mockMvc.perform(get("/absencerequest/pending").session(sesionEmpleado))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/absencerequest/7/approve").param("reason", "ok").session(sesionEmpleado))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/absencerequest/7/reject").param("reason", "no").session(sesionEmpleado))
                .andExpect(status().isForbidden());

        verify(absenceRequestService, never()).approve(anyLong(), anyLong(), anyString());
        verify(absenceRequestService, never()).reject(anyLong(), anyLong(), anyString());
    }

    @Test
    void aprobarRedirigeALasPendientesConAviso() throws Exception {
        mockMvc.perform(post("/absencerequest/7/approve").param("reason", "Todo cubierto")
                        .header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest/pending"))
                .andExpect(flash().attribute("mensajeOk", "Solicitud aprobada"));

        verify(absenceRequestService).approve(7L, 1L, "Todo cubierto");
    }

    @Test
    void aprobarSinMotivoLlamaAlServicioConElMotivoANull() throws Exception {
        mockMvc.perform(post("/absencerequest/7/approve"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest/pending"));

        verify(absenceRequestService).approve(7L, 1L, null);
    }

    @Test
    void unMotivoEnBlancoLlegaAlServicioComoNull() throws Exception {
        mockMvc.perform(post("/absencerequest/7/approve").param("reason", "   "))
                .andExpect(status().is3xxRedirection());

        verify(absenceRequestService).approve(7L, 1L, null);
    }

    @Test
    void elMotivoLlegaAlServicioSinEspaciosEnLosExtremos() throws Exception {
        mockMvc.perform(post("/absencerequest/7/reject").param("reason", "  Temporada alta  "))
                .andExpect(status().is3xxRedirection());

        verify(absenceRequestService).reject(7L, 1L, "Temporada alta");
    }

    @Test
    void siNoSePuedeAprobarRedirigeConLaClaveDelError() throws Exception {
        doThrow(new ApplicationException("absencerequest.noCoverage"))
                .when(absenceRequestService).approve(7L, 1L, null);

        mockMvc.perform(post("/absencerequest/7/approve"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest/pending"))
                .andExpect(flash().attribute("errorKey", "error.absencerequest.noCoverage"));
    }

    @Test
    void rechazarRedirigeALasPendientesConAviso() throws Exception {
        mockMvc.perform(post("/absencerequest/7/reject").param("reason", "Temporada alta")
                        .header("Accept-Language", "es"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest/pending"))
                .andExpect(flash().attribute("mensajeOk", "Solicitud rechazada"));

        verify(absenceRequestService).reject(7L, 1L, "Temporada alta");
    }

    @Test
    void rechazarSinMotivoRedirigeConLaClaveDelError() throws Exception {
        doThrow(new ApplicationException("absencerequest.reasonRequired"))
                .when(absenceRequestService).reject(7L, 1L, null);

        mockMvc.perform(post("/absencerequest/7/reject"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/absencerequest/pending"))
                .andExpect(flash().attribute("errorKey", "error.absencerequest.reasonRequired"));
    }

    private MockHttpServletRequestBuilder solicitudValida() {
        return post("/absencerequest")
                .param("type", "VACATION")
                .param("startDate", "2026-10-19")
                .param("endDate", "2026-10-23");
    }
}
