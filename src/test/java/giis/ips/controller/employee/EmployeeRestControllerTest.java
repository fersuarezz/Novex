package giis.ips.controller.employee;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EmployeeRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class EmployeeRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private EmployeeService employeeService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", Role.EMPLOYEE, true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.changeToUser(2)).thenReturn(empleado);
    }

    @Test
    void desactivarUnEmpleadoDevuelveElMensaje() throws Exception {
        mockMvc.perform(post("/api/employees/5/deactivate").header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Empleado eliminado correctamente"));

        verify(employeeService).deactivateEmployee(5L);
    }

    @Test
    void desactivarUnEmpleadoInexistenteDevuelve404ConElDetalle() throws Exception {
        doThrow(new NotFoundException("employee.notFound")).when(employeeService).deactivateEmployee(99L);

        mockMvc.perform(post("/api/employees/99/deactivate").header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el empleado"));
    }

    @Test
    void soloSePuedeDesactivarConPost() throws Exception {
        mockMvc.perform(get("/api/employees/5/deactivate"))
                .andExpect(status().isMethodNotAllowed());

        verify(employeeService, never()).deactivateEmployee(anyLong());
    }

    @Test
    void unEmpleadoNoPuedeDesactivarEmpleados() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/api/employees/5/deactivate").session(session))
                .andExpect(status().isForbidden());

        verify(employeeService, never()).deactivateEmployee(anyLong());
    }
}
