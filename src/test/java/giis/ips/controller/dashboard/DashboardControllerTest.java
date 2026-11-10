package giis.ips.controller.dashboard;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.dashboard.DashboardDto;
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
}
