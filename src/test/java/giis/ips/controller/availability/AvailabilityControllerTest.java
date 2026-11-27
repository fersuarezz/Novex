package giis.ips.controller.availability;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.availability.EmployeeDetailDto;
import giis.ips.domain.model.availability.EmployeeStatus;
import giis.ips.domain.model.availability.FacilityAvailabilityDto;
import giis.ips.domain.model.availability.TeamAvailabilityDto;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.availability.AvailabilityService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {AvailabilityController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class})
class AvailabilityControllerTest {

    private static final LocalDateTime WEDNESDAY_10 = LocalDateTime.of(2026, 10, 7, 10, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AvailabilityService availabilityService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    private final EmployeeDto carlos =
            new EmployeeDto(2, "11111111H", "Carlos", "Martínez Ruiz", "carlos@example.com", null, 1L);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
    }

    // --- Vista por instalaciones ---

    @Test
    void sinFechaNiHoraLasInstalacionesNoConsultanLaDisponibilidad() throws Exception {
        mockMvc.perform(get("/availability/facilities"))
                .andExpect(status().isOk())
                .andExpect(view().name("availability/facilities"))
                .andExpect(model().attributeDoesNotExist("instant", "facilities"));

        verifyNoInteractions(availabilityService);
    }

    @Test
    void conFechaYHoraLasInstalacionesMuestranLaDisponibilidad() throws Exception {
        List<FacilityAvailabilityDto> instalaciones = List.of(
                new FacilityAvailabilityDto(1, "Piscina Municipal Centro", 1L, List.of()));
        when(availabilityService.getAvailabilityByFacilities(WEDNESDAY_10)).thenReturn(instalaciones);

        mockMvc.perform(get("/availability/facilities").param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("availability/facilities"))
                .andExpect(model().attribute("instant", WEDNESDAY_10))
                .andExpect(model().attribute("facilities", instalaciones));
    }

    @Test
    void soloConLaFechaLasInstalacionesNoConsultanLaDisponibilidad() throws Exception {
        mockMvc.perform(get("/availability/facilities").param("date", "2026-10-07"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("instant", "facilities"));

        verifyNoInteractions(availabilityService);
    }

    // --- Vista por equipos ---

    @Test
    void sinFechaNiHoraLosEquiposNoConsultanLaDisponibilidad() throws Exception {
        mockMvc.perform(get("/availability/teams"))
                .andExpect(status().isOk())
                .andExpect(view().name("availability/teams"))
                .andExpect(model().attributeDoesNotExist("instant", "teams"));

        verifyNoInteractions(availabilityService);
    }

    @Test
    void conFechaYHoraLosEquiposMuestranLaDisponibilidad() throws Exception {
        List<TeamAvailabilityDto> equipos = List.of(new TeamAvailabilityDto(1, "Mantenimiento Norte", List.of()));
        when(availabilityService.getAvailabilityByTeams(WEDNESDAY_10)).thenReturn(equipos);

        mockMvc.perform(get("/availability/teams").param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(status().isOk())
                .andExpect(view().name("availability/teams"))
                .andExpect(model().attribute("instant", WEDNESDAY_10))
                .andExpect(model().attribute("teams", equipos));
    }

    // --- Detalle de un empleado ---

    @Test
    void elDetalleMuestraElEstadoDelEmpleado() throws Exception {
        EmployeeDetailDto detalle = new EmployeeDetailDto(carlos, "Mantenimiento Norte", EmployeeStatus.AVAILABLE);
        when(availabilityService.getEmployeeDetail(2, WEDNESDAY_10)).thenReturn(detalle);

        mockMvc.perform(get("/availability/employees/2")
                        .param("date", "2026-10-07").param("time", "10:00").param("from", "TEAMS"))
                .andExpect(status().isOk())
                .andExpect(view().name("availability/employee-detail"))
                .andExpect(model().attribute("employeeDetail", detalle))
                .andExpect(model().attribute("instant", WEDNESDAY_10))
                .andExpect(model().attribute("backView", AvailabilityView.TEAMS));
    }

    @Test
    void sinIndicarElOrigenElDetalleVuelveAInstalaciones() throws Exception {
        when(availabilityService.getEmployeeDetail(2, WEDNESDAY_10))
                .thenReturn(new EmployeeDetailDto(carlos, "Mantenimiento Norte", EmployeeStatus.AVAILABLE));

        mockMvc.perform(get("/availability/employees/2").param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(model().attribute("backView", AvailabilityView.FACILITIES));
    }

    @Test
    void elDetalleSinFechaRedirigeALaVistaDeOrigen() throws Exception {
        mockMvc.perform(get("/availability/employees/2").param("from", "TEAMS"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/availability/teams"));

        mockMvc.perform(get("/availability/employees/2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/availability/facilities"));

        verifyNoInteractions(availabilityService);
    }

    @Test
    void elDetalleDeUnEmpleadoInexistenteDevuelve404() throws Exception {
        when(availabilityService.getEmployeeDetail(99, WEDNESDAY_10))
                .thenThrow(new NotFoundException("employee.notFound"));

        mockMvc.perform(get("/availability/employees/99").param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }

    // --- Parámetros no válidos ---

    @Test
    void unaFechaConFormatoNoValidoMuestraElError() throws Exception {
        mockMvc.perform(get("/availability/facilities")
                        .header("Accept-Language", "es")
                        .param("date", "abc").param("time", "10:00"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("mensaje", "La fecha no tiene un formato válido"));

        verifyNoInteractions(availabilityService);
    }

    @Test
    void unaHoraConFormatoNoValidoMuestraElError() throws Exception {
        mockMvc.perform(get("/availability/teams")
                        .header("Accept-Language", "es")
                        .param("date", "2026-10-07").param("time", "xx"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("mensaje", "La hora no tiene un formato válido"));

        verifyNoInteractions(availabilityService);
    }

    @Test
    void unOrigenNoValidoEnElDetalleDevuelve400() throws Exception {
        mockMvc.perform(get("/availability/employees/2")
                        .param("date", "2026-10-07").param("time", "10:00").param("from", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error"));
    }

    // --- Permisos ---

    @Test
    void unEmpleadoNoPuedeConsultarLaDisponibilidad() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/availability/facilities").session(session)
                        .param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/availability/teams").session(session)
                        .param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/availability/employees/2").session(session)
                        .param("date", "2026-10-07").param("time", "10:00"))
                .andExpect(status().isForbidden());

        verify(availabilityService, never()).getAvailabilityByFacilities(any());
        verify(availabilityService, never()).getAvailabilityByTeams(any());
        verify(availabilityService, never()).getEmployeeDetail(anyLong(), any());
    }
}
