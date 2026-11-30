package giis.ips.controller.booking;

import giis.ips.domain.model.booking.CancellationPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingCancellation;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.booking.BookingService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

@WebMvcTest(controllers = {ClientBookingController.class, ProfileController.class})
@EnableConfigurationProperties(CancellationPolicy.class)
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class ClientBookingControllerTest {

    private static final long CLIENT_ID = 3L;
    private static final LocalDate DIA = LocalDate.of(2026, 11, 20);
    private static final FacilityDto PADEL = new FacilityDto(6, "Pádel",
            new FacilityTypeDto("PADEL", BookType.COLLECTIVE), 4, null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private BookingService bookingService;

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
        // El servicio resuelve lo elegido: aquí, la instalación 6 es la de pádel y cualquier otra no existe
        when(bookingService.formData(eq(CLIENT_ID), any(), any(), any())).thenAnswer(inv -> formulario(
                inv.getArgument(1), inv.getArgument(2), inv.getArgument(3), List.of()));
        when(bookingService.listMine(CLIENT_ID)).thenReturn(List.of());

        sesionCliente = sesionDe(CLIENT_ID);
    }

    @Test
    void cancelarRedirigeALaListaConElResultado() throws Exception {
        when(bookingService.cancel(CLIENT_ID, 40L)).thenReturn(
                new BookingCancellation(BookingCancellation.Outcome.CANCELLED, true, null));

        mockMvc.perform(post("/my-bookings/40/cancel").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/my-bookings"))
                .andExpect(flash().attribute("mensajeOk", "Reserva cancelada. Se te ha devuelto el uso del bono."))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    void siLaCancelacionLePenalizaSoloSeAvisaDeLaCancelacion() throws Exception {
        when(bookingService.cancel(CLIENT_ID, 40L)).thenReturn(new BookingCancellation(
                BookingCancellation.Outcome.CANCELLED, false, LocalDateTime.of(2026, 11, 27, 10, 0)));

        mockMvc.perform(post("/my-bookings/40/cancel").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/my-bookings"))
                .andExpect(flash().attribute("mensajeOk",
                        "Reserva cancelada. Como faltaban menos de 12 horas, no se te devuelve el uso del bono."))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    void siNoSePuedeCancelarSeVuelveConElError() throws Exception {
        when(bookingService.cancel(CLIENT_ID, 40L)).thenThrow(new ValidationException("booking.cancel.tooLate", 1L));

        mockMvc.perform(post("/my-bookings/40/cancel").session(sesionCliente).header("Accept-Language", "es"))
                .andExpect(redirectedUrl("/my-bookings"))
                .andExpect(flash().attribute("mensajeError",
                        "Solo se puede cancelar una reserva hasta 1 hora antes de que empiece"));
    }

    private static BookingFormData formulario(Long facilityId, LocalDate date, Integer hours,
                                              List<AvailableSlotDto> slots) {
        return new BookingFormData(List.of(PADEL), Map.of(), Map.of("PADEL", 1L), List.of(),
                facilityId != null && facilityId == 6 ? PADEL : null, date != null ? date : DIA,
                hours != null ? hours : 1, slots, List.of());
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session));
        return session;
    }

    @Test
    void laListaMuestraLasInstalacionesYLasReservasDelSocio() throws Exception {
        mockMvc.perform(get("/my-bookings").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/mine"))
                .andExpect(model().attributeExists("form", "upcoming", "now"))
                .andExpect(model().attributeDoesNotExist("facility", "slots"));

        verify(bookingService).formData(CLIENT_ID, null, null, null);
        verify(bookingService).listMine(CLIENT_ID);
    }

    @Test
    void reservarUnaInstalacionAbreSuFormularioConLoQueDevuelveElServicio() throws Exception {
        List<AvailableSlotDto> horas = List.of(new AvailableSlotDto(LocalTime.of(18, 0)));
        when(bookingService.formData(CLIENT_ID, 6L, DIA, 2)).thenReturn(formulario(6L, DIA, 2, horas));

        mockMvc.perform(get("/my-bookings/new").param("facilityId", "6").param("date", "2026-11-20")
                        .param("hours", "2").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/new"))
                .andExpect(model().attribute("facility", PADEL))
                .andExpect(model().attribute("date", DIA))
                .andExpect(model().attribute("hours", 2))
                .andExpect(model().attribute("slots", horas));
    }

    @Test
    void sinUnaInstalacionQueSePuedaReservarSeVuelveALaLista() throws Exception {
        mockMvc.perform(get("/my-bookings/new").session(sesionCliente))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-bookings"));
        mockMvc.perform(get("/my-bookings/new").param("facilityId", "7").session(sesionCliente))
                .andExpect(redirectedUrl("/my-bookings"));
    }

    @Test
    void reservarEnGrupoRedirigeConAviso() throws Exception {
        mockMvc.perform(post("/my-bookings").session(sesionCliente).header("Accept-Language", "es")
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333p"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/my-bookings"))
                .andExpect(flash().attribute("mensajeOk", "Reserva del grupo hecha"));

        verify(bookingService).book(CLIENT_ID,
                new NewBookingDto(6, LocalDateTime.of(2026, 11, 20, 18, 0), List.of("33333333P")));
    }

    @Test
    void reservarDosHorasPasaLaDuracionAlServicio() throws Exception {
        mockMvc.perform(post("/my-bookings").session(sesionCliente)
                        .param("facilityId", "6").param("date", "2026-11-20").param("hours", "2").param("time", "18:00"))
                .andExpect(status().is3xxRedirection());

        verify(bookingService).book(CLIENT_ID,
                new NewBookingDto(6, LocalDateTime.of(2026, 11, 20, 18, 0), List.of(), 2));
    }

    @Test
    void siNoSePuedeReservarSeVuelveALaPaginaConElMotivoYLoElegido() throws Exception {
        when(bookingService.book(anyLong(), any())).thenThrow(new ValidationException("booking.slotTaken"));

        mockMvc.perform(post("/my-bookings").session(sesionCliente).header("Accept-Language", "es")
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333P"))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/new"))
                .andExpect(model().attribute("error", "La instalación ya está reservada a esa hora"))
                .andExpect(model().attribute("facility", PADEL))
                .andExpect(model().attribute("time", LocalTime.of(18, 0)));
        verify(bookingService).findPartners(List.of("33333333P"));
    }

    @Test
    void losFallosSePasanALaVistaSeparadosPorMiembro() throws Exception {
        MemberProblem propio = new MemberProblem(null, "noPass", List.of("Pistas de Pádel"));
        MemberProblem sinBono = new MemberProblem("33333333P", "noPass", List.of("Pistas de Pádel"));
        MemberProblem pronto = new MemberProblem("33333333P", "hoursLimit", List.of("Pistas de Pádel", "20-11-2026", LocalTime.of(20, 0), 2));
        MemberProblem desconocido = new MemberProblem("99999999X", "notFound", List.of());
        when(bookingService.book(anyLong(), any()))
                .thenThrow(new BookingMembersException(List.of(propio, sinBono, pronto, desconocido)));

        mockMvc.perform(post("/my-bookings").session(sesionCliente)
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333P", "99999999X"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("error"))
                .andExpect(model().attribute("ownProblems", List.of(propio)))
                .andExpect(model().attribute("partnerProblems", Map.of(
                        "33333333P", List.of(sinBono, pronto),
                        "99999999X", List.of(desconocido))));
    }

    @Test
    void anadirUnCompaneroPorDniPideAlServicioElGrupoNuevoSinReservar() throws Exception {
        when(bookingService.addPartner(CLIENT_ID, List.of("33333333P"), "44444444a"))
                .thenReturn(List.of("33333333P", "44444444A"));

        mockMvc.perform(post("/my-bookings/partners").session(sesionCliente)
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333P").param("nif", "44444444a"))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/new"))
                .andExpect(model().attribute("time", LocalTime.of(18, 0)));

        verify(bookingService).findPartners(List.of("33333333P", "44444444A"));
        verify(bookingService, never()).book(anyLong(), any());
    }

    @Test
    void siElDniNoEsDeUnSocioSeAvisaYElGrupoNoCambia() throws Exception {
        when(bookingService.addPartner(CLIENT_ID, List.of("33333333P"), "99999999X"))
                .thenThrow(new ValidationException("booking.partnerNotFound", "99999999X"));

        mockMvc.perform(post("/my-bookings/partners").session(sesionCliente).header("Accept-Language", "es")
                        .param("facilityId", "6").param("date", "2026-11-20")
                        .param("partnerNifs", "33333333P").param("nif", "99999999X"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("partnerError", "No hay ningún socio activo con el DNI 99999999X"))
                .andExpect(model().attribute("nif", "99999999X"));

        verify(bookingService).findPartners(List.of("33333333P"));
    }

    @Test
    void quitarUnCompaneroPideAlServicioElGrupoQueQueda() throws Exception {
        when(bookingService.removePartner(List.of("33333333P", "44444444A"), "33333333P"))
                .thenReturn(List.of("44444444A"));

        mockMvc.perform(post("/my-bookings/partners").session(sesionCliente)
                        .param("facilityId", "6").param("date", "2026-11-20")
                        .param("partnerNifs", "33333333P", "44444444A").param("remove", "33333333P"))
                .andExpect(status().isOk());

        verify(bookingService).findPartners(List.of("44444444A"));
        verify(bookingService, never()).addPartner(anyLong(), any(), any());
    }

    @Test
    void soloUnClientePuedeReservar() throws Exception {
        mockMvc.perform(get("/my-bookings").session(sesionDe(1))).andExpect(status().isForbidden());
        mockMvc.perform(post("/my-bookings").session(sesionDe(1))
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00"))
                .andExpect(status().isForbidden());

        verify(bookingService, never()).book(anyLong(), any());
    }
}
