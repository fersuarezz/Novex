package giis.ips.security;

import giis.ips.config.WebConfig;
import giis.ips.controller.devTools.DevToolsController;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {DevToolsController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class RoleInterceptorTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", Role.EMPLOYEE, true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.changeToUser(2)).thenReturn(empleado);
    }

    @Test
    void adminPuedeEntrarEnDevTools() throws Exception {
        mockMvc.perform(get("/dev-tools"))
                .andExpect(status().isOk())
                .andExpect(view().name("devtools/index"));
    }

    @Test
    void employeeRecibeForbiddenEnDevTools() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/dev-tools").session(session).header("Accept-Language", "es"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("mensaje", "No tiene permisos para acceder a este recurso"));
    }

    @Test
    void alCambiarAEmployeeSeBloqueaDevToolsEnLaMismaSesion() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/dev-tools").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/dev-tools").session(session).header("Accept-Language", "es"))
                .andExpect(status().isForbidden());
    }
}
