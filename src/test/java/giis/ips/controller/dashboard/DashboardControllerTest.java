package giis.ips.controller.dashboard;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.DashboardDto;
import giis.ips.domain.model.dashboard.CompareBy;
import giis.ips.domain.model.dashboard.ComparisonDto;
import giis.ips.domain.model.dashboard.ComparisonRequest;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.dashboard.DashboardActivity;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DashboardPeriod;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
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
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class})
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

    @MockitoBean
    private CubeAssembler cubeAssembler;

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
        when(dashboardService.compare(any())).thenReturn(new ComparisonDto(List.of()));
        when(dashboardService.explore(any())).thenReturn(new ComparisonDto(List.of()));
        when(cubeAssembler.assemble(any(), any(), any(), any(), any())).thenReturn("{}");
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

    private static ComparisonRequest en(DashboardFilter filter) {
        return new ComparisonRequest(OCTUBRE, filter);
    }

    @Test
    void sinElegirPorQuePartirSeComparanBonosYCursillos() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("period", "YEAR"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("comparing", true))
                .andExpect(model().attribute("rows", new Axis(CompareBy.ACTIVITY, List.of("PASSES", "COURSES"))))
                .andExpect(model().attributeExists("comparison"));

        verify(dashboardService).compare(List.of(
                en(new DashboardFilter(null, null, DashboardActivity.PASSES)),
                en(new DashboardFilter(null, null, DashboardActivity.COURSES))));
        verify(dashboardService, never()).getDashboard(any(DashboardPeriod.class), any());
    }

    @Test
    void sePuedenCompararInstalaciones() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY").param("pick", "1", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("rows", new Axis(CompareBy.FACILITY, List.of("1", "2"))));

        verify(dashboardService).compare(List.of(
                en(new DashboardFilter(1L, null, null)), en(new DashboardFilter(2L, null, null))));
    }

    @Test
    void partirPorTipoYLimitarABonosSonLosTiposDeBono() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "TYPE").param("pick", "POOL", "TENNIS")
                        .param("activity", "PASSES"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(List.of(
                en(new DashboardFilter(null, "POOL", DashboardActivity.PASSES)),
                en(new DashboardFilter(null, "TENNIS", DashboardActivity.PASSES))));
    }

    @Test
    void partirPorActividadYLimitarAUnTipoComparaBonosYCursillosDeEseTipo() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "ACTIVITY")
                        .param("pick", "PASSES", "COURSES").param("facilityType", "TENNIS"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(List.of(
                en(new DashboardFilter(null, "TENNIS", DashboardActivity.PASSES)),
                en(new DashboardFilter(null, "TENNIS", DashboardActivity.COURSES))));
    }

    @Test
    void sePuedeCompararLaMismaInstalacionEnPeriodosDistintos() throws Exception {
        DateRange enero26 = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        DateRange enero27 = new DateRange(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));
        DashboardFilter pista = new DashboardFilter(3L, null, null);

        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "PERIOD")
                        .param("pick", "2026-01-01_2026-01-31", "2027-01-01_2027-01-31").param("facilityId", "3"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("rows", new Axis(CompareBy.PERIOD,
                        List.of("2026-01-01_2026-01-31", "2027-01-01_2027-01-31"))));

        verify(dashboardService).compare(List.of(
                new ComparisonRequest(enero26, pista), new ComparisonRequest(enero27, pista)));
    }

    @Test
    void losPeriodosMalFormadosOQueAcabanAntesDeEmpezarSeIgnoran() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "PERIOD")
                        .param("pick", "2026-01-01_2026-01-31", "2026-03-31_2026-03-01", "enero", "2026-02-01", "2026-02-01_2026-02-28"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(List.of(
                new ComparisonRequest(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)), DashboardFilter.NONE),
                new ComparisonRequest(new DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)), DashboardFilter.NONE)));
    }

    @Test
    void conUnaSolaOpcionNoSeComparaYSePideMarcarOtra() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY").param("pick", "1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("comparison"));

        verify(dashboardService, never()).compare(any());
    }

    @Test
    void sinMarcarNadaNoSeComparaPeroNoSeVuelveALosBonosYCursillos() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "TYPE"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("rows", new Axis(CompareBy.TYPE, List.of())));

        verify(dashboardService, never()).compare(any());
    }

    @Test
    void lasOpcionesRepetidasOMalFormadasSeIgnoran() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY")
                        .param("pick", "1", "1", "pista", "", "2"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(List.of(
                en(new DashboardFilter(1L, null, null)), en(new DashboardFilter(2L, null, null))));
    }

    @Test
    void seComparaComoMuchoSeisOpciones() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY")
                        .param("pick", "1", "2", "3", "4", "5", "6", "7", "8"))
                .andExpect(status().isOk());

        verify(dashboardService).compare(org.mockito.ArgumentMatchers.argThat(requests -> requests.size() == 6));
    }

    @Test
    void sinElModoCompararLasOpcionesNoSeUsan() throws Exception {
        mockMvc.perform(get("/dashboard").param("by", "FACILITY").param("pick", "1", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("comparing", false));

        verify(dashboardService, never()).compare(any());
        verify(dashboardService, never()).explore(any());
    }

    @Test
    void unaDimensionDesconocidaEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "COLOR"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void compararConAlgoQueNoExisteDaNoEncontrado() throws Exception {
        when(dashboardService.compare(any())).thenThrow(new NotFoundException("facility.notFound"));

        mockMvc.perform(get("/dashboard").param("mode", "compare").param("by", "FACILITY").param("pick", "98", "99"))
                .andExpect(status().isNotFound());
    }

    // --- Exploración ---

    @Test
    void alEntrarEnExplorarSeCruzanBonosYCursillosConLosTiposDeInstalacion() throws Exception {
        when(facilityService.getFacilityTypes()).thenReturn(List.of(
                new FacilityTypeDto("POOL", BookType.INDIVIDUAL), new FacilityTypeDto("TENNIS", BookType.COLLECTIVE)));

        mockMvc.perform(get("/dashboard").param("mode", "explore"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("exploring", true))
                .andExpect(model().attribute("rows", new Axis(CompareBy.ACTIVITY, List.of("PASSES", "COURSES"))))
                .andExpect(model().attribute("cols", new Axis(CompareBy.TYPE, List.of("POOL", "TENNIS"))))
                .andExpect(model().attributeExists("cubeJson"));

        verify(dashboardService).explore(List.of(
                en(new DashboardFilter(null, "POOL", DashboardActivity.PASSES)),
                en(new DashboardFilter(null, "TENNIS", DashboardActivity.PASSES)),
                en(new DashboardFilter(null, "POOL", DashboardActivity.COURSES)),
                en(new DashboardFilter(null, "TENNIS", DashboardActivity.COURSES))));
    }

    @Test
    void lasCeldasSeCruzanPorFilasYColumnas() throws Exception {
        DateRange enero = new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        DateRange febrero = new DateRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28));

        mockMvc.perform(get("/dashboard").param("mode", "explore")
                        .param("by", "FACILITY").param("pick", "1", "2")
                        .param("by2", "PERIOD").param("pick2", "2026-01-01_2026-01-31", "2026-02-01_2026-02-28"))
                .andExpect(status().isOk());

        verify(dashboardService).explore(List.of(
                new ComparisonRequest(enero, new DashboardFilter(1L, null, null)),
                new ComparisonRequest(febrero, new DashboardFilter(1L, null, null)),
                new ComparisonRequest(enero, new DashboardFilter(2L, null, null)),
                new ComparisonRequest(febrero, new DashboardFilter(2L, null, null))));
    }

    @Test
    void sinSegundaDimensionSoloHayFilas() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "explore").param("by", "TYPE").param("pick", "POOL", "TENNIS"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("cols", (Object) null));

        verify(dashboardService).explore(List.of(
                en(new DashboardFilter(null, "POOL", null)), en(new DashboardFilter(null, "TENNIS", null))));
    }

    @Test
    void dosDimensionesQueSePisanNoSeCruzan() throws Exception {
        // La misma dimensión dos veces, o una instalación con un tipo (la instalación ya dice su tipo)
        mockMvc.perform(get("/dashboard").param("mode", "explore").param("by", "FACILITY").param("pick", "1", "2")
                        .param("by2", "TYPE").param("pick2", "POOL", "TENNIS"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("cols", (Object) null));

        verify(dashboardService).explore(List.of(
                en(new DashboardFilter(1L, null, null)), en(new DashboardFilter(2L, null, null))));
    }

    @Test
    void sinNadaQueCruzarNoSeCalculaNada() throws Exception {
        mockMvc.perform(get("/dashboard").param("mode", "explore").param("by", "TYPE"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("comparison", "cubeJson"));

        verify(dashboardService, never()).explore(any());
    }
}
