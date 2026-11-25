package giis.ips.controller.pass;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.pass.NewPassDto;
import giis.ips.domain.model.pass.PassPurchaseDto;
import giis.ips.domain.model.pass.PassPurchaseDto.Discount;
import giis.ips.domain.model.pass.PassPurchaseDto.PassDetail;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PassRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
class PassRestControllerTest {

    private static final long CLIENT_ID = 3L;
    private static final String PRICE = "/api/passes/price";
    private static final String PASSES = "/api/passes";
    private static final String DOS_BONOS_JSON =
            "[{\"facilityType\":\"POOL\",\"uses\":5},{\"facilityType\":\"POOL\",\"uses\":5}]";

    private static final NewPassDto PISCINA_5 = new NewPassDto("POOL", 5);
    private static final List<NewPassDto> DOS_BONOS = List.of(PISCINA_5, PISCINA_5);

    // Lo que devuelve el servicio: las descripciones son códigos de mensaje sin traducir
    private static final PassPurchaseDto COMPRA = new PassPurchaseDto(
            List.of(new PassDetail(PISCINA_5, new BigDecimal("10.00")), new PassDetail(PISCINA_5, new BigDecimal("10.00"))),
            new BigDecimal("20.00"),
            List.of(new Discount("pass.discount.pack", new BigDecimal("0.20"), new BigDecimal("4.00")),
                    new Discount("pass.discount.family", new BigDecimal("0.05"), new BigDecimal("0.80"))),
            new BigDecimal("15.20"));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private PassService passService;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto cliente = new UserDto(CLIENT_ID, "Sergio", "Ramos Iglesias", true);

    private MockHttpSession sesionCliente;

    @BeforeEach
    void setUp() throws Exception {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(CLIENT_ID)).thenReturn(cliente);
        when(userService.getRoles(CLIENT_ID)).thenReturn(Set.of(Role.CLIENT));

        sesionCliente = sesionDe(CLIENT_ID);
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session));
        return session;
    }

    private MockHttpServletRequestBuilder pedir(String url, String json, String idioma) {
        return post(url).session(sesionCliente).header("Accept-Language", idioma)
                .contentType(MediaType.APPLICATION_JSON).content(json);
    }

    // --- Consultar el precio ---

    @Test
    void consultarElPrecioDevuelveElDesgloseConLosDescuentosTraducidos() throws Exception {
        when(passService.consultPrice(CLIENT_ID, DOS_BONOS)).thenReturn(COMPRA);

        mockMvc.perform(pedir(PRICE, DOS_BONOS_JSON, "es"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passes.length()").value(2))
                .andExpect(jsonPath("$.passes[0].pass.facilityType").value("POOL"))
                .andExpect(jsonPath("$.passes[0].pass.uses").value(5))
                .andExpect(jsonPath("$.passes[0].price").value(10.00))
                .andExpect(jsonPath("$.subtotal").value(20.00))
                .andExpect(jsonPath("$.discounts[0].description").value("Descuento por pack"))
                .andExpect(jsonPath("$.discounts[0].percent").value(0.20))
                .andExpect(jsonPath("$.discounts[0].amount").value(4.00))
                .andExpect(jsonPath("$.discounts[1].description").value("Descuento familiar"))
                .andExpect(jsonPath("$.total").value(15.20));
    }

    @Test
    void losDescuentosSeTraducenAlIdiomaDelUsuario() throws Exception {
        when(passService.consultPrice(CLIENT_ID, DOS_BONOS)).thenReturn(COMPRA);

        mockMvc.perform(pedir(PRICE, DOS_BONOS_JSON, "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.discounts[0].description").value("Pack discount"))
                .andExpect(jsonPath("$.discounts[1].description").value("Family discount"));
    }

    @Test
    void siElPackNoEsValidoDevuelveElMotivo() throws Exception {
        when(passService.consultPrice(CLIENT_ID, List.of(new NewPassDto("POOL", 7))))
                .thenThrow(new ValidationException("pass.invalidType", 7));

        mockMvc.perform(pedir(PRICE, "[{\"facilityType\":\"POOL\",\"uses\":7}]", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("No existe un tipo de bono de 7 usos"));
    }

    @Test
    void unPackVacioDevuelveElMotivo() throws Exception {
        when(passService.consultPrice(CLIENT_ID, List.of())).thenThrow(new ValidationException("pass.empty"));

        mockMvc.perform(pedir(PRICE, "[]", "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Debes seleccionar al menos un bono"));
    }

    // --- Comprar ---

    @Test
    void comprarDevuelveCreadoYAvisaDeCuantosBonosYPorCuanto() throws Exception {
        when(passService.buyPasses(CLIENT_ID, DOS_BONOS)).thenReturn(COMPRA);

        mockMvc.perform(pedir(PASSES, DOS_BONOS_JSON, "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Has comprado 2 bonos por 15,20 €"));
    }

    @Test
    void elAvisoDeCompraUsaElSingularConUnSoloBono() throws Exception {
        PassPurchaseDto unBono = new PassPurchaseDto(List.of(new PassDetail(PISCINA_5, new BigDecimal("10.00"))),
                new BigDecimal("10.00"), List.of(), new BigDecimal("10.00"));
        when(passService.buyPasses(CLIENT_ID, List.of(PISCINA_5))).thenReturn(unBono);

        mockMvc.perform(pedir(PASSES, "[{\"facilityType\":\"POOL\",\"uses\":5}]", "es"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Has comprado 1 bono por 10,00 €"));
    }

    @Test
    void siNoPuedeComprarDevuelveElMotivo() throws Exception {
        when(passService.buyPasses(CLIENT_ID, DOS_BONOS))
                .thenThrow(new ValidationException("pass.invalidFacilityType", "POOL"));

        mockMvc.perform(pedir(PASSES, DOS_BONOS_JSON, "es"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El tipo de instalación «POOL» no admite bonos"));
    }

    @Test
    void soloUnClientePuedeConsultarElPrecioOComprar() throws Exception {
        MockHttpSession sesionAdmin = sesionDe(1);

        mockMvc.perform(post(PRICE).session(sesionAdmin).contentType(MediaType.APPLICATION_JSON).content(DOS_BONOS_JSON))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(PASSES).session(sesionAdmin).contentType(MediaType.APPLICATION_JSON).content(DOS_BONOS_JSON))
                .andExpect(status().isForbidden());

        verify(passService, never()).consultPrice(anyLong(), any());
        verify(passService, never()).buyPasses(anyLong(), any());
    }
}
