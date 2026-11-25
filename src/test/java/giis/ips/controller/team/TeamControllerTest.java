package giis.ips.controller.team;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.team.CoverageDto;
import giis.ips.domain.model.team.DayCoverageDto;
import giis.ips.domain.model.team.NewTeamDto;
import giis.ips.domain.model.team.TimeRangeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.team.TeamService;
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

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {TeamController.class, TeamRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class})
class TeamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private TeamService teamService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(teamService.openingHours()).thenReturn(new TimeRangeDto(LocalTime.of(7, 0), LocalTime.of(22, 0)));
    }

    @Test
    void elAdminVeElListadoDeEquipos() throws Exception {
        mockMvc.perform(get("/teams"))
                .andExpect(status().isOk())
                .andExpect(view().name("teams/index"))
                .andExpect(model().attributeExists("teams"));
    }

    @Test
    void elAdminVeElFormularioDeCreacion() throws Exception {
        mockMvc.perform(get("/teams/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("teams/new"))
                .andExpect(model().attributeExists("team", "employees", "facilities", "openingDays", "openingHours"));
    }

    @Test
    void unEmpleadoNoPuedeGestionarEquipos() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/teams/new").session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/teams").session(session).param("name", "Nuevo"))
                .andExpect(status().isForbidden());
        verify(teamService, never()).createTeam(any());
    }

    @Test
    void crearEquipoRedirigeAlListado() throws Exception {
        mockMvc.perform(post("/teams")
                        .param("name", "Equipo Centro")
                        .param("employeeIds", "9", "10")
                        .param("facilityIds", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teams"))
                .andExpect(flash().attributeExists("mensajeOk"));

        verify(teamService).createTeam(new NewTeamDto("Equipo Centro", List.of(9L, 10L), List.of(5L)));
    }

    @Test
    void siFallaLaValidacionSeVuelveAlFormularioConElError() throws Exception {
        when(teamService.createTeam(any())).thenThrow(new ValidationException("team.minMembers", 2));

        mockMvc.perform(post("/teams")
                        .header("Accept-Language", "es")
                        .param("name", "Equipo Centro")
                        .param("employeeIds", "9")
                        .param("facilityIds", "5"))
                .andExpect(status().isOk())
                .andExpect(view().name("teams/new"))
                .andExpect(model().attribute("error", "Un equipo debe tener al menos 2 empleados"))
                .andExpect(model().attribute("team", new NewTeamDto("Equipo Centro", List.of(9L), List.of(5L))));
    }

    @Test
    void laApiDevuelveLaCobertura() throws Exception {
        when(teamService.calculateCoverage(List.of(9L, 10L))).thenReturn(new CoverageDto(List.of(
                new DayCoverageDto(DayOfWeek.MONDAY, List.of()),
                new DayCoverageDto(DayOfWeek.SATURDAY,
                        List.of(new TimeRangeDto(LocalTime.of(7, 0), LocalTime.of(14, 0)))))));

        mockMvc.perform(post("/api/teams/coverage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeIds\": [9, 10]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days[0].day").value("MONDAY"))
                .andExpect(jsonPath("$.days[0].gaps").isEmpty())
                .andExpect(jsonPath("$.days[1].day").value("SATURDAY"))
                .andExpect(jsonPath("$.days[1].gaps[0].start").value(startsWith("07:00")))
                .andExpect(jsonPath("$.days[1].gaps[0].end").value(startsWith("14:00")));
    }

    @Test
    void laApiAceptaUnaListaVacia() throws Exception {
        when(teamService.calculateCoverage(List.of())).thenReturn(new CoverageDto(List.of()));

        mockMvc.perform(post("/api/teams/coverage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }
}
