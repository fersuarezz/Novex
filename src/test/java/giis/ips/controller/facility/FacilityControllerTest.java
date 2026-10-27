package giis.ips.controller.facility;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementHistoryDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {FacilityController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class FacilityControllerTest {
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.NONE);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private FacilityService facilityService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", Role.EMPLOYEE, true);
    private final UserDto usuario = new UserDto(8, "Sergio", "Ramos", Role.CLIENT, true);

    private final FacilityDto piscina = new FacilityDto(1, "Piscina Centro", POOL, 20, 1L);

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, usuario));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.changeToUser(8)).thenReturn(usuario);
    }

    @Test
    void elAdminVeTodasLasInstalaciones() throws Exception {
        when(facilityService.getFacilities(null, 1)).thenReturn(List.of(piscina));

        mockMvc.perform(get("/facilities"))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/list"))
                .andExpect(model().attribute("facilities", List.of(piscina)))
                .andExpect(model().attributeDoesNotExist("selectedType"));
    }

    @Test
    void laVistaRecibeLasPiscinasQuePuedeMedirElEmpleado() throws Exception {
        when(facilityService.getFacilities(null, 2)).thenReturn(List.of(piscina));
        when(facilityService.getMeasurablePoolIds(2)).thenReturn(Set.of(1L));

        mockMvc.perform(get("/facilities").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("measurablePoolIds", Set.of(1L)));
    }

    @Test
    void filtrarPorPiscinasPasaElTipoAlServicio() throws Exception {
        when(facilityService.getFacilityTypes()).thenReturn(List.of(POOL));
        when(facilityService.getFacilities("POOL", 1)).thenReturn(List.of(piscina));

        mockMvc.perform(get("/facilities").param("type", "POOL"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedType", "POOL"))
                .andExpect(model().attribute("facilities", List.of(piscina)));
    }

    @Test
    void unTipoDesconocidoEsUnaPeticionIncorrecta() throws Exception {
        mockMvc.perform(get("/facilities").param("type", "SAUNA"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unUsuarioNoPuedeVerLasInstalaciones() throws Exception {
        MockHttpSession session = sesionDe(8);

        mockMvc.perform(get("/facilities").session(session)).andExpect(status().isForbidden());

        verify(facilityService, never()).getFacilities(any(), anyLong());
    }

    @Test
    void muestraElHistorialDeMedicionesDeUnaPiscina() throws Exception {
        PoolMeasurementHistoryDto medicion = new PoolMeasurementHistoryDto(3, new BigDecimal("7.4"),
                new BigDecimal("1.2"), new BigDecimal("100"), new BigDecimal("40"), new BigDecimal("250"),
                LocalDateTime.of(2026, 10, 14, 9, 30), "Carlos Martinez Ruiz", 7L);
        when(facilityService.getPool(1)).thenReturn(piscina);
        when(facilityService.getMeasurementHistory(1, 2)).thenReturn(List.of(medicion));

        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(2)))
                .andExpect(status().isOk())
                .andExpect(view().name("facility/measurements"))
                .andExpect(model().attribute("facility", piscina))
                .andExpect(model().attribute("measurements", List.of(medicion)));
    }

    @Test
    void unEmpleadoDeOtroEquipoNoPuedeVerElHistorial() throws Exception {
        when(facilityService.getPool(1)).thenReturn(piscina);
        when(facilityService.getMeasurementHistory(1, 2)).thenThrow(new ForbiddenException("measurement.notTeamMember"));

        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(2)))
                .andExpect(status().isForbidden());
    }

    @Test
    void elHistorialDeUnaInstalacionInexistenteDa404() throws Exception {
        when(facilityService.getPool(99)).thenThrow(new NotFoundException("facility.notFound"));

        mockMvc.perform(get("/facilities/99/measurements").session(sesionDe(2)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unUsuarioNoPuedeVerElHistorialDeMediciones() throws Exception {
        mockMvc.perform(get("/facilities/1/measurements").session(sesionDe(8)))
                .andExpect(status().isForbidden());

        verify(facilityService, never()).getMeasurementHistory(anyLong(), anyLong());
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session))
                .andExpect(status().is3xxRedirection());
        return session;
    }
}
