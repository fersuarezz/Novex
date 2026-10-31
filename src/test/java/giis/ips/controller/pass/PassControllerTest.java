package giis.ips.controller.pass;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassTypeDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.pass.PassService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {PassController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class PassControllerTest {

    private static final long CLIENT_ID = 3L;

    private static final FacilityTypeDto PISCINA = new FacilityTypeDto("POOL", BookType.PASS);
    private static final FacilityTypeDto GIMNASIO = new FacilityTypeDto("GYM", BookType.PASS);
    private static final FacilityTypeDto OTRA = new FacilityTypeDto("OTHER", BookType.NONE);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PassService passService;

    @MockitoBean
    private FacilityService facilityService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto cliente = new UserDto(CLIENT_ID, "Sergio", "Ramos Iglesias", true);

    private final PassDto bonoPiscina = new PassDto(1, 3, LocalDateTime.of(2026, 9, 1, 10, 0), "POOL", CLIENT_ID, 1);
    private final PassDto bonoGimnasio = new PassDto(2, 5, LocalDateTime.of(2026, 10, 20, 18, 30), "GYM", CLIENT_ID, 2);

    private MockHttpSession sesionCliente;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(CLIENT_ID)).thenReturn(cliente);
        when(userService.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));
        when(facilityService.getFacilityTypes()).thenReturn(List.of(GIMNASIO, OTRA, PISCINA));

        sesionCliente = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(CLIENT_ID)).session(sesionCliente))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void elClienteVeSusBonosYSoloLosTiposDeInstalacionDeBono() throws Exception {
        when(passService.getPasses(CLIENT_ID)).thenReturn(List.of(bonoGimnasio, bonoPiscina));

        mockMvc.perform(get("/passes").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(view().name("passes/index"))
                .andExpect(model().attribute("passes", List.of(bonoGimnasio, bonoPiscina)))
                .andExpect(model().attribute("facilityTypes", List.of(GIMNASIO, PISCINA)));
    }

    @Test
    void filtrarPorTipoDeInstalacionMuestraSoloSusBonos() throws Exception {
        when(passService.getPasses(CLIENT_ID)).thenReturn(List.of(bonoGimnasio, bonoPiscina));

        mockMvc.perform(get("/passes").param("facilityType", "POOL").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(model().attribute("passes", List.of(bonoPiscina)))
                .andExpect(model().attribute("selectedFacilityType", "POOL"));
    }

    @Test
    void unFiltroVacioMuestraTodosLosBonos() throws Exception {
        when(passService.getPasses(CLIENT_ID)).thenReturn(List.of(bonoGimnasio, bonoPiscina));

        mockMvc.perform(get("/passes").param("facilityType", "").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(model().attribute("passes", List.of(bonoGimnasio, bonoPiscina)));
    }

    @Test
    void laPantallaDeCompraOfreceLosTiposDeInstalacionDeBonoYLosTiposDeBono() throws Exception {
        List<PassTypeDto> tipos = List.of(new PassTypeDto(1, 5, new BigDecimal("10.00")));
        when(passService.getPassTypes()).thenReturn(tipos);

        mockMvc.perform(get("/passes/new").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(view().name("passes/new"))
                .andExpect(model().attribute("facilityTypes", List.of(GIMNASIO, PISCINA)))
                .andExpect(model().attribute("passTypes", tipos));
    }

    @Test
    void soloUnClientePuedeVerLasPaginasDeBonos() throws Exception {
        mockMvc.perform(get("/passes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/passes/new")).andExpect(status().isForbidden());

        verify(passService, never()).getPasses(anyLong());
    }
}
