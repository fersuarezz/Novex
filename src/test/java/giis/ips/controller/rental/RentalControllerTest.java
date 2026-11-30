package giis.ips.controller.rental;

import giis.ips.config.ClockConfig;
import giis.ips.config.ClubHours;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalStatus;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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

@WebMvcTest(controllers = {RentalController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class RentalControllerTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 1);
    private static final NewRentalDto ALQUILER = NewRentalDto.forNewCompany(6L, DIA, "Deportes Norte S.L.",
            "info@norte.es", "B12345678");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RentalService rentalService;

    @MockitoBean
    private ClubHours clubHours;

    private final UserDto admin = new UserDto(1, "Laura", "García López", true);
    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto cliente = new UserDto(3, "Sergio", "Ramos Iglesias", true);

    @BeforeEach
    void setUp() throws ApplicationException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin, empleado, cliente));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
        when(userService.changeToUser(2)).thenReturn(empleado);
        when(userService.getRoles(2)).thenReturn(Set.of(Role.EMPLOYEE));
        when(userService.changeToUser(3)).thenReturn(cliente);
        when(userService.getRoles(3)).thenReturn(Set.of(Role.CLIENT));
        when(clubHours.opening()).thenReturn(LocalTime.of(8, 0));
        when(clubHours.closing()).thenReturn(LocalTime.of(22, 0));
        when(rentalService.firstRentableDate()).thenReturn(DIA);
    }

    @Test
    void elAdminVeLosAlquileres() throws Exception {
        mockMvc.perform(get("/rentals"))
                .andExpect(status().isOk())
                .andExpect(view().name("rentals/index"))
                .andExpect(model().attributeExists("rentals", "today"));

        verify(rentalService).listRentals();
    }

    @Test
    void elFormularioOfreceLasInstalacionesYElPrimerDia() throws Exception {
        mockMvc.perform(get("/rentals/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("rentals/new"))
                .andExpect(model().attributeExists("rental", "facilities", "companies", "openingHours"))
                .andExpect(model().attribute("firstDate", DIA));
    }

    @Test
    void soloElAdminEntraEnLaVistaDeEmpresaExterna() throws Exception {
        for (String userId : List.of("2", "3")) {
            MockHttpSession session = new MockHttpSession();
            mockMvc.perform(post("/profile/change").param("userId", userId).session(session))
                    .andExpect(status().is3xxRedirection());

            mockMvc.perform(get("/rentals").session(session)).andExpect(status().isForbidden());
            mockMvc.perform(get("/rentals/new").session(session)).andExpect(status().isForbidden());
            mockMvc.perform(alquilerValido().session(session)).andExpect(status().isForbidden());
            mockMvc.perform(post("/rentals/5/deposit").param("returned", "500").session(session))
                    .andExpect(status().isForbidden());
        }
        verify(rentalService, never()).rent(any());
        verify(rentalService, never()).resolveDeposit(anyLong(), any());
    }

    @Test
    void alAlquilarVuelveAlListadoConElAviso() throws Exception {
        when(rentalService.rent(ALQUILER)).thenReturn(creado());

        mockMvc.perform(alquilerValido().locale(Locale.forLanguageTag("es")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rentals"))
                .andExpect(flash().attribute("mensajeOk", "Alquilado a Deportes Norte S.L. el 1 dic 2026. Pagado: 983,00 €."));
    }

    @Test
    void conUnaEmpresaHabitualNoHaceFaltaEscribirSusDatos() throws Exception {
        when(rentalService.rent(NewRentalDto.forCompany(6L, DIA, 4L))).thenReturn(creado());

        mockMvc.perform(post("/rentals").param("facilityId", "6").param("date", DIA.toString())
                        .param("companyId", "4").locale(Locale.forLanguageTag("es")))
                .andExpect(redirectedUrl("/rentals"))
                .andExpect(flash().attribute("mensajeOk", "Alquilado a Deportes Norte S.L. el 1 dic 2026. Pagado: 983,00 €."));
    }

    @Test
    void sinElegirEmpresaHabitualSeDaDeAltaUnaNueva() throws Exception {
        when(rentalService.rent(ALQUILER)).thenReturn(creado());

        mockMvc.perform(alquilerValido().param("companyId", ""))
                .andExpect(redirectedUrl("/rentals"));

        verify(rentalService).rent(ALQUILER);
    }

    @Test
    void siNoSePuedeAlquilarVuelveAlFormularioConElMotivo() throws Exception {
        when(rentalService.rent(ALQUILER)).thenThrow(new ValidationException("rental.alreadyRented", DIA));

        mockMvc.perform(alquilerValido().locale(Locale.forLanguageTag("es")))
                .andExpect(status().isOk())
                .andExpect(view().name("rentals/new"))
                .andExpect(model().attribute("error", "La instalación ya está alquilada a otra empresa el 1 dic 2026"))
                .andExpect(model().attributeExists("rental", "facilities"));
    }

    @Test
    void sinInstalacionNiDiaNoSeIntentaAlquilar() throws Exception {
        mockMvc.perform(post("/rentals").param("companyName", "Norte"))
                .andExpect(status().isOk())
                .andExpect(view().name("rentals/new"))
                .andExpect(model().attributeExists("error"));

        verify(rentalService, never()).rent(any());
    }

    @Test
    void siSeDevuelveTodaLaFianzaSeAvisaDeQueSeDevuelveEntera() throws Exception {
        when(rentalService.resolveDeposit(5L, new BigDecimal("500.00"))).thenReturn(revisado(new BigDecimal("0.00")));

        mockMvc.perform(post("/rentals/5/deposit").param("returned", "500.00").locale(Locale.forLanguageTag("es")))
                .andExpect(redirectedUrl("/rentals"))
                .andExpect(flash().attribute("mensajeOk", "Fianza de Deportes Norte S.L. devuelta entera: 500,00 €."));
    }

    @Test
    void seDevuelveLaCantidadIndicadaYSeDescuentaElResto() throws Exception {
        when(rentalService.resolveDeposit(5L, new BigDecimal("379.50"))).thenReturn(revisado(new BigDecimal("120.50")));

        mockMvc.perform(post("/rentals/5/deposit").param("returned", "379.50").locale(Locale.forLanguageTag("es")))
                .andExpect(redirectedUrl("/rentals"))
                .andExpect(flash().attribute("mensajeOk",
                        "Fianza de Deportes Norte S.L. revisada: se devuelven 379,50 € y se descuentan 120,50 €."));
    }

    @Test
    void siNoSePuedeRevisarLaFianzaSeAvisa() throws Exception {
        when(rentalService.resolveDeposit(5L, new BigDecimal("600")))
                .thenThrow(new ValidationException("rental.invalidReturned", new BigDecimal("500.00")));

        mockMvc.perform(post("/rentals/5/deposit").param("returned", "600").locale(Locale.forLanguageTag("es")))
                .andExpect(redirectedUrl("/rentals"))
                .andExpect(flash().attributeExists("mensajeError"));
    }

    private MockHttpServletRequestBuilder alquilerValido() {
        return post("/rentals")
                .param("facilityId", "6")
                .param("date", DIA.toString())
                .param("companyName", "Deportes Norte S.L.")
                .param("companyEmail", "info@norte.es")
                .param("companyCif", "B12345678");
    }

    /** Alquiler recién creado con una reserva de socio cancelada: 480 + 3 + 500. */
    private static RentalDto creado() {
        return new RentalDto(9L, DIA, 6L, "Pistas de Pádel", "Deportes Norte S.L.", "info@norte.es", "B12345678",
                new BigDecimal("480.00"), new BigDecimal("3.00"), new BigDecimal("500.00"), null, null,
                RentalStatus.ACTIVE, null, null, LocalDateTime.of(2026, 11, 23, 10, 0));
    }

    private static RentalDto revisado(BigDecimal deduction) {
        return new RentalDto(5L, DIA, 6L, "Pistas de Pádel", "Deportes Norte S.L.", "info@norte.es", "B12345678",
                new BigDecimal("480.00"), new BigDecimal("0.00"), new BigDecimal("500.00"), deduction,
                LocalDateTime.of(2026, 12, 2, 9, 0), RentalStatus.ACTIVE, null, null, LocalDateTime.of(2026, 11, 23, 10, 0));
    }
}
