package giis.ips.controller.devTools;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.devTools.DevToolsService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {DevToolsController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class DevToolsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FacilityService facilityService;

    @MockitoBean
    private DevToolsService devToolsService;

    @BeforeEach
    void setUp() throws Exception {
        UserDto admin = new UserDto(1, "Laura", "García López", true);
        when(userService.listActiveUsers()).thenReturn(List.of(admin));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
    }

    @Test
    void laRaizDeDevToolsLlevaALaBaseDeDatos() throws Exception {
        mockMvc.perform(get("/dev-tools"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dev-tools/database"));
    }

    @Test
    void laPaginaDeBaseDeDatosOfreceLosDatosDeCadaDesarrollador() throws Exception {
        when(devToolsService.listDataSets()).thenReturn(List.of("diego", "maria"));

        mockMvc.perform(get("/dev-tools/database"))
                .andExpect(status().isOk())
                .andExpect(view().name("devtools/database"))
                .andExpect(model().attribute("dataSets", List.of("diego", "maria")))
                .andExpect(model().attribute("loginMode", giis.ips.security.LoginMode.DROPDOWN))
                .andExpect(model().attribute("loginModes", giis.ips.security.LoginMode.values()));
    }

    @Test
    void laPaginaDeInstalacionesRecibeLosTiposYLasFormasDeReserva() throws Exception {
        List<FacilityTypeDto> tipos = List.of(new FacilityTypeDto("POOL", BookType.INDIVIDUAL, true));
        when(facilityService.getFacilityTypes()).thenReturn(tipos);

        mockMvc.perform(get("/dev-tools/facilities"))
                .andExpect(status().isOk())
                .andExpect(view().name("devtools/facilities"))
                .andExpect(model().attribute("types", tipos))
                .andExpect(model().attribute("bookTypes", BookType.values()));
    }
}
