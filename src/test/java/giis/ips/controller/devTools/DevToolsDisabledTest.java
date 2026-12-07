package giis.ips.controller.devTools;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.devTools.DevToolsService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sin {@code app.devtools.enabled} (el valor por defecto) las herramientas de desarrollo no existen: ni páginas
 * ni API ni servicio.
 */
@WebMvcTest(controllers = {DevToolsController.class, DevToolsRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class DevToolsDisabledTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FacilityService facilityService;

    @Test
    void laPaginaDeBaseDeDatosNoExiste() throws Exception {
        mockMvc.perform(get("/dev-tools/database")).andExpect(status().isNotFound());
    }

    @Test
    void laApiNoExiste() throws Exception {
        mockMvc.perform(post("/api/dev-tools/reset")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/dev-tools/load")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/dev-tools/login-mode").param("mode", "LOGIN")).andExpect(status().isNotFound());
    }

    @Test
    void noSeCreaNingunBeanDeLasHerramientas() {
        assertEquals(0, context.getBeanNamesForType(DevToolsController.class).length);
        assertEquals(0, context.getBeanNamesForType(DevToolsRestController.class).length);
        assertEquals(0, context.getBeanNamesForType(DevToolsService.class).length);
    }
}
