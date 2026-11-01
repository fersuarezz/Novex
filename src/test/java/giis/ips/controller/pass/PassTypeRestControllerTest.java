package giis.ips.controller.pass;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.pass.PassService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PassTypeRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class, RestExceptionHandler.class})
class PassTypeRestControllerTest {

    private static final long CLIENT_ID = 3L;
    private static final String TIPO = "/api/pass-types/1";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PassService passService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto cliente = new UserDto(CLIENT_ID, "Sergio", "Ramos Iglesias", true);

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(CLIENT_ID)).thenReturn(cliente);
        when(userService.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));
    }

    private MockHttpServletRequestBuilder actualizar(String json) {
        return put(TIPO).header("Accept-Language", "es").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    @Test
    void actualizarUnTipoDevuelveElAviso() throws Exception {
        mockMvc.perform(actualizar("{\"uses\":12,\"basePrice\":\"20.50\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Tipo de bono actualizado"));

        verify(passService).updatePassType(1, 12, new BigDecimal("20.50"));
    }

    @Test
    void siLosUsosYaLosTieneOtroTipoDevuelveElMotivo() throws Exception {
        doThrow(new ValidationException("pass.usesTaken", 10))
                .when(passService).updatePassType(1, 10, new BigDecimal("20.50"));

        mockMvc.perform(actualizar("{\"uses\":10,\"basePrice\":\"20.50\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Ya existe un tipo de bono de 10 usos"));
    }

    @Test
    void actualizarUnTipoInexistenteEsNoEncontrado() throws Exception {
        doThrow(new NotFoundException("pass.typeNotFound"))
                .when(passService).updatePassType(1, 12, new BigDecimal("20.50"));

        mockMvc.perform(actualizar("{\"uses\":12,\"basePrice\":\"20.50\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el tipo de bono"));
    }

    @Test
    void sinUsosOSinPrecioNoSeLlamaAlServicio() throws Exception {
        mockMvc.perform(actualizar("{\"basePrice\":\"20.50\"}")).andExpect(status().isBadRequest());
        mockMvc.perform(actualizar("{\"uses\":12}")).andExpect(status().isBadRequest());

        verify(passService, never()).updatePassType(anyLong(), anyInt(), any());
    }

    @Test
    void soloElAdminPuedeActualizarUnTipo() throws Exception {
        MockHttpSession sesionCliente = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(CLIENT_ID)).session(sesionCliente));

        mockMvc.perform(put(TIPO).session(sesionCliente).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"uses\":12,\"basePrice\":\"20.50\"}"))
                .andExpect(status().isForbidden());

        verify(passService, never()).updatePassType(anyLong(), anyInt(), any());
    }

    @Test
    void eliminarUnTipoDevuelveElAviso() throws Exception {
        mockMvc.perform(delete(TIPO).header("Accept-Language", "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Tipo de bono eliminado"));

        verify(passService).deletePassType(1);
    }

    @Test
    void eliminarUnTipoInexistenteEsNoEncontrado() throws Exception {
        doThrow(new NotFoundException("pass.typeNotFound")).when(passService).deletePassType(1);

        mockMvc.perform(delete(TIPO).header("Accept-Language", "es"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe el tipo de bono"));
    }

    @Test
    void soloElAdminPuedeEliminarUnTipo() throws Exception {
        MockHttpSession sesionCliente = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(CLIENT_ID)).session(sesionCliente));

        mockMvc.perform(delete(TIPO).session(sesionCliente)).andExpect(status().isForbidden());

        verify(passService, never()).deletePassType(anyLong());
    }
}
