package giis.ips.controller.dashboard;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.dashboard.DashboardService;
import giis.ips.service.facility.FacilityService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.mockito.Mockito.never;

@WebMvcTest(controllers = {DashboardController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class DashboardControllerTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private FacilityService facilityService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.changeToUser(3)).thenReturn(cliente);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT));
        when(dashboardService.rangeOf(any())).thenReturn(OCTUBRE);
        when(dashboardService.compare(any(), any())).thenAnswer(invocation ->
                new ComparisonDto(invocation.getArgument(0), List.of()));
        when(dashboardService.getDashboard(any(), any())).thenAnswer(invocation -> new DashboardDto(
                invocation.getArgument(0), OCTUBRE, invocation.getArgument(1), List.of()));
    }

    @Test
    void sinParametrosMuestraElMesEnCursoDeTodoElClub() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard/index"))
                .andExpect(model().attributeExists("dashboard", "periods", "activities", "facilities", "facilityTypes"));

        verify(dashboardService).getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE);
    }

    @Test
    void elPeriodoYLosFiltrosLleganAlServicio() throws Exception {
        mockMvc.perform(get("/dashboard").param("period", "WEEK").param("facilityType", "POOL").param("activity", "COURSES"))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboard(DashboardPeriod.WEEK, new DashboardFilter(null, "POOL", DashboardActivity.COURSES));
    }

    @Test
    void laOpcionTodosDeLosDesplegablesNoFiltra() throws Exception {
        mockMvc.perform(get("/dashboard").param("period", "YEAR").param("facilityId", "").param("facilityType", "").param("activity", ""))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboard(DashboardPeriod.YEAR, DashboardFilter.NONE);
    }

    @Test
    void sePuedeFiltrarPorInstalacion() throws Exception {
        mockMvc.perform(get("/dashboard").param("facilityId", "3"))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboard(DashboardPeriod.MONTH, new DashboardFilter(3L, null, null));
    }

    @Test
    void unPeriodoDesconocidoEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/dashboard").param("period", "DECADE"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(dashboardService);
    }

    @Test
    void filtrarPorAlgoQueNoExisteDaNoEncontrado() throws Exception {
        when(dashboardService.getDashboard(DashboardPeriod.MONTH, new DashboardFilter(99L, null, null)))
                .thenThrow(new NotFoundException("facility.notFound"));

        mockMvc.perform(get("/dashboard").param("facilityId", "99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void elEmpleadoYElClienteNoPuedenVerElDashboard() throws Exception {
        for (String userId : List.of("2", "3")) {
            MockHttpSession session = new MockHttpSession();
            mockMvc.perform(post("/profile/change").param("userId", userId).session(session))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/dashboard").session(session)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(dashboardService);
    }

    // --- Rango propio ---

    @Test
    void unRangoPropioSePideAlServicioSinPeriodo() throws Exception {
        mockMvc.perform(get("/dashboard").param("from", "2026-03-10").param("to", "2026-04-02"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("customRange", new DateRange(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 4, 2))));

        verify(dashboardService).getDashboardInRange(
                new DateRange(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 4, 2)), DashboardFilter.NONE);
    }

    @Test
    void siSeEligeUnPeriodoMandaSobreLasFechas() throws Exception {
        mockMvc.perform(get("/dashboard").param("period", "WEEK").param("from", "2026-03-10").param("to", "2026-04-02"))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboard(DashboardPeriod.WEEK, DashboardFilter.NONE);
    }

    @Test
    void unRangoQueAcabaAntesDeEmpezarSeIgnoraYSeAvisa() throws Exception {
        mockMvc.perform(get("/dashboard").param("from", "2026-04-02").param("to", "2026-03-10"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("invalidRange", true));

        verify(dashboardService).getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE);
    }

    @Test
    void conSoloUnaFechaSeEsperaALaOtra() throws Exception {
        mockMvc.perform(get("/dashboard").param("from", "2026-03-10"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("invalidRange", false));

        verify(dashboardService).getDashboard(DashboardPeriod.MONTH, DashboardFilter.NONE);
    }

    // --- Comparación ---

    @Test
    void sinElegirPorQuePartirSeComparanBonosYCursillos() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("period", "YEAR"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("comparing", true))
                .andExpect(model().attribute("compareBy", CompareBy.ACTIVITY))
                .andExpect(model().attributeExists("comparison"));

        verify(dashboardService).compare(OCTUBRE, List.of(
                new DashboardFilter(null, null, DashboardActivity.PASSES),
                new DashboardFilter(null, null, DashboardActivity.COURSES)));
        verify(dashboardService, never()).getDashboard(any(DashboardPeriod.class), any());
    }

    @Test
    void sePuedenCompararInstalaciones() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY").param("pick", "1", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("picked", List.of("1", "2")));

        verify(dashboardService).compare(OCTUBRE, List.of(
                new DashboardFilter(1L, null, null), new DashboardFilter(2L, null, null)));
    }

    @Test
    void partirPorTipoYLimitarABonosSonLosTiposDeBono() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "TYPE").param("pick", "POOL", "TENNIS")
                        .param("activity", "PASSES"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(OCTUBRE, List.of(
                new DashboardFilter(null, "POOL", DashboardActivity.PASSES),
                new DashboardFilter(null, "TENNIS", DashboardActivity.PASSES)));
    }

    @Test
    void partirPorActividadYLimitarAUnTipoCompara_bonosYCursillosDeEseTipo() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "ACTIVITY")
                        .param("pick", "PASSES", "COURSES").param("facilityType", "TENNIS"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(OCTUBRE, List.of(
                new DashboardFilter(null, "TENNIS", DashboardActivity.PASSES),
                new DashboardFilter(null, "TENNIS", DashboardActivity.COURSES)));
    }

    @Test
    void conUnaSolaOpcionNoSeComparaYSePideMarcarOtra() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY").param("pick", "1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("comparison"))
                .andExpect(model().attribute("comparedFilters", List.of(new DashboardFilter(1L, null, null))));

        verify(dashboardService, never()).compare(any(), any());
    }

    @Test
    void sinMarcarNadaNoSeComparaPeroNoSeVuelveALosBonosYCursillos() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "TYPE"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("picked", List.of()));

        verify(dashboardService, never()).compare(any(), any());
    }

    @Test
    void lasOpcionesRepetidasOMalFormadasSeIgnoran() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY")
                        .param("pick", "1", "1", "pista", "", "2"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(OCTUBRE, List.of(
                new DashboardFilter(1L, null, null), new DashboardFilter(2L, null, null)));
    }

    @Test
    void seComparaComoMuchoSeisOpciones() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY")
                        .param("pick", "1", "2", "3", "4", "5", "6", "7", "8"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(any(), org.mockito.ArgumentMatchers.argThat(filters -> filters.size() == 6));
    }

    @Test
    void sinElModoCompararLasOpcionesNoSeUsan() throws Exception {
        mockMvc.perform(get("/dashboard").param("by", "FACILITY").param("pick", "1", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("comparing", false));

        verify(dashboardService, never()).compare(any(), any());
    }

    @Test
    void unaDimensionDesconocidaEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "COLOR"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void compararConAlgoQueNoExisteDaNoEncontrado() throws Exception {
        when(dashboardService.compare(any(), any())).thenThrow(new NotFoundException("facility.notFound"));

        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY").param("pick", "98", "99"))
                .andExpect(status().isNotFound());
    }
}
