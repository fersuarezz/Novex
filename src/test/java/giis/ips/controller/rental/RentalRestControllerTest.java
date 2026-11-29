package giis.ips.controller.rental;

import giis.ips.config.WebConfig;
import giis.ips.controller.RestExceptionHandler;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.ProfileSession;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.rental.RentalService;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {RentalRestController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, RestExceptionHandler.class})
class RentalRestControllerTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RentalService rentalService;

    @BeforeEach
    void setUp() throws ApplicationException {
        UserDto admin = new UserDto(1, "Laura", "García López", true);
        UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);
        when(userService.listActiveUsers()).thenReturn(List.of(admin, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(3)).thenReturn(cliente);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT));
    }

    @Test
    void elPresupuestoLlevaElDesgloseYLosTotales() throws Exception {
        when(rentalService.quote(6L, DIA)).thenReturn(new RentalQuoteDto(new BigDecimal("480.00"), 3,
                new BigDecimal("3.00"), new BigDecimal("9.00"), new BigDecimal("500.00")));

        mockMvc.perform(get("/api/rentals/quote").param("facilityId", "6").param("date", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(480.00))
                .andExpect(jsonPath("$.affectedBookings").value(3))
                .andExpect(jsonPath("$.usePrice").value(3.00))
                .andExpect(jsonPath("$.usesCharge").value(9.00))
                .andExpect(jsonPath("$.deposit").value(500.00))
                .andExpect(jsonPath("$.rentalTotal").value(489.00))
                .andExpect(jsonPath("$.total").value(989.00));
    }

    @Test
    void siNoSePuedeAlquilarDiceElMotivo() throws Exception {
        when(rentalService.quote(6L, DIA)).thenThrow(new ValidationException("rental.maintenanceOpen"));

        mockMvc.perform(get("/api/rentals/quote").param("facilityId", "6").param("date", "2026-12-01")
                        .locale(Locale.forLanguageTag("es")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "La instalación tiene una orden de mantenimiento abierta: no se puede alquilar"));
    }

    @Test
    void unDiaValidoSinInstalacionNoDevuelveNada() throws Exception {
        mockMvc.perform(get("/api/rentals/date-check").param("date", "2026-12-01"))
                .andExpect(status().isNoContent());
        verify(rentalService).checkDate(DIA);
    }

    @Test
    void unDiaQueElClubCierraDiceElMotivo() throws Exception {
        LocalDate domingo = LocalDate.of(2026, 11, 29);
        doThrow(new ValidationException("rental.clubClosed")).when(rentalService).checkDate(domingo);

        mockMvc.perform(get("/api/rentals/date-check").param("date", "2026-11-29")
                        .locale(Locale.forLanguageTag("es")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Ese día el club está cerrado"));
    }

    @Test
    void soloElAdminPidePresupuestos() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "3").session(session));

        mockMvc.perform(get("/api/rentals/quote").param("facilityId", "6").param("date", "2026-12-01").session(session))
                .andExpect(status().isForbidden());
    }
}
