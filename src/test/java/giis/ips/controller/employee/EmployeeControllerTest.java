package giis.ips.controller.employee;

import giis.ips.config.ClubHours;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.employee.EmployeeService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {EmployeeController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class})
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private ClubHours clubHours;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(clubHours.opening()).thenReturn(LocalTime.of(8, 0));
        when(clubHours.closing()).thenReturn(LocalTime.of(22, 0));
    }

    @Test
    void elAdminVeElListadoDeEmpleados() throws Exception {
        List<EmployeeDto> empleados = List.of(
                new EmployeeDto(5L, "12345678Z", "Ana", "López", "ana@example.com", null,null));
        when(employeeService.getAllActiveEmployees()).thenReturn(empleados);

        mockMvc.perform(get("/employees"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee/list"))
                .andExpect(model().attribute("employees", empleados))
                .andExpect(model().attributeExists("dias", "tipos", "horas", "hoy"));
    }

    @Test
    void unEmpleadoNoPuedeGestionarEmpleados() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/employees").session(session)).andExpect(status().isForbidden());

        verify(employeeService, never()).getAllActiveEmployees();
    }
}
