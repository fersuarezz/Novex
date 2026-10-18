package giis.ips.security;

import giis.ips.config.WebConfig;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProfileController.class)
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class,
        RoleInterceptorTest.ProtectedController.class})
class RoleInterceptorTest {

    @RestController
    static class ProtectedController {

        @RequiresRole(Role.ADMIN)
        @GetMapping("/admin-only")
        String adminOnly() {
            return "ok";
        }
    }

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
    void adminPuedeEntrarEnRutaProtegida() throws Exception {
        mockMvc.perform(get("/admin-only"))
                .andExpect(status().isOk());
    }

    @Test
    void employeeRecibeForbiddenEnRutaProtegida() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/profile/change").param("userId", "2").session(session))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/admin-only").session(session).header("Accept-Language", "es"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No tiene permisos para acceder a este recurso"));
    }

    @Test
    void sinAdminActivoRutaProtegidaDaForbidden() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(empleado));

        mockMvc.perform(get("/admin-only").header("Accept-Language", "es"))
                .andExpect(status().isForbidden());
    }
}
