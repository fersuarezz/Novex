package giis.ips.controller.pass;

import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.pass.PassTypeDto;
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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {PassTypeController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class})
class PassTypeControllerTest {

    private static final long CLIENT_ID = 3L;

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

    @Test
    void elAdminVeLosTiposDeBono() throws Exception {
        List<PassTypeDto> tipos = List.of(new PassTypeDto(1, 5, new BigDecimal("10.00")));
        when(passService.getPassTypes()).thenReturn(tipos);

        mockMvc.perform(get("/pass-types"))
                .andExpect(status().isOk())
                .andExpect(view().name("passes/types"))
                .andExpect(model().attribute("passTypes", tipos));
    }

    @Test
    void crearUnTipoVuelveALaListaConElAviso() throws Exception {
        mockMvc.perform(post("/pass-types").param("uses", "20").param("basePrice", "32.50")
                        .header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/pass-types"))
                .andExpect(flash().attribute("mensajeOk", "Tipo de bono creado"));

        verify(passService).createPassType(20, new BigDecimal("32.50"));
    }

    @Test
    void siNoSePuedeCrearVuelveALaListaConElError() throws Exception {
        when(passService.createPassType(5, BigDecimal.TEN)).thenThrow(new ValidationException("pass.usesTaken", 5));

        mockMvc.perform(post("/pass-types").param("uses", "5").param("basePrice", "10")
                        .header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/pass-types"))
                .andExpect(flash().attribute("error", "Ya existe un tipo de bono de 5 usos"))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    void eliminarUnTipoVuelveALaListaConElAviso() throws Exception {
        mockMvc.perform(post("/pass-types/1/delete").header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/pass-types"))
                .andExpect(flash().attribute("mensajeOk", "Tipo de bono eliminado"));

        verify(passService).deletePassType(1);
    }

    @Test
    void eliminarUnTipoInexistenteVuelveALaListaConElError() throws Exception {
        doThrow(new NotFoundException("pass.typeNotFound")).when(passService).deletePassType(99);

        mockMvc.perform(post("/pass-types/99/delete").header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/pass-types"))
                .andExpect(flash().attribute("error", "No existe el tipo de bono"));
    }

    @Test
    void soloElAdminPuedeGestionarLosTiposDeBono() throws Exception {
        MockHttpSession sesionCliente = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(CLIENT_ID)).session(sesionCliente));

        mockMvc.perform(get("/pass-types").session(sesionCliente)).andExpect(status().isForbidden());
        mockMvc.perform(post("/pass-types").param("uses", "5").param("basePrice", "10").session(sesionCliente))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/pass-types/1/delete").session(sesionCliente)).andExpect(status().isForbidden());

        verify(passService, never()).getPassTypes();
        verify(passService, never()).createPassType(anyInt(), any());
        verify(passService, never()).deletePassType(anyLong());
    }
}
