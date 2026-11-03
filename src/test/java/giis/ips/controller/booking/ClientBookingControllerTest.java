package giis.ips.controller.booking;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.BookingMembersException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.booking.AvailableSlotDto;
import giis.ips.domain.model.booking.BookingFormData;
import giis.ips.domain.model.booking.MemberProblem;
import giis.ips.domain.model.booking.NewBookingDto;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.TypeUsage;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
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
@Import({WebConfig.class, RoleInterceptor.class, ProfileSession.class, ClockConfig.class})
class ClientBookingControllerTest {

    private static final long CLIENT_ID = 3L;
    private static final LocalDate DIA = LocalDate.of(2026, 11, 20);
    private static final FacilityDto PADEL = new FacilityDto(6, "Pádel",
            new FacilityTypeDto("PADEL", TypeUsage.COLLECTIVE), 4, null);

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
        when(bookingService.formData(CLIENT_ID)).thenReturn(new BookingFormData(List.of(PADEL), Map.of()));

        sesionCliente = sesionDe(CLIENT_ID);
    }

    private MockHttpSession sesionDe(long userId) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", String.valueOf(userId)).session(session));
        return session;
    }

    @Test
    void sinInstalacionElegidaNoHayHorasLibres() throws Exception {
        mockMvc.perform(get("/my-bookings").session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/mine"))
                .andExpect(model().attributeExists("form", "bookings", "date", "today", "now"))
                .andExpect(model().attributeDoesNotExist("slots"));

        verify(bookingService, never()).availableSlots(anyLong(), any());
    }

    @Test
    void alElegirInstalacionYDiaSeMuestranSusHorasLibres() throws Exception {
        List<AvailableSlotDto> horas = List.of(new AvailableSlotDto(LocalTime.of(18, 0)));
        when(bookingService.availableSlots(6, DIA)).thenReturn(horas);

        mockMvc.perform(get("/my-bookings").param("facilityId", "6").param("date", "2026-11-20")
                        .session(sesionCliente))
                .andExpect(status().isOk())
                .andExpect(model().attribute("facility", PADEL))
                .andExpect(model().attribute("date", DIA))
                .andExpect(model().attribute("slots", horas));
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
    void siNoSePuedeReservarSeVuelveALaPaginaConElMotivoYLoElegido() throws Exception {
        when(bookingService.book(anyLong(), any())).thenThrow(new ValidationException("booking.slotTaken"));

        mockMvc.perform(post("/my-bookings").session(sesionCliente).header("Accept-Language", "es")
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333P"))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/mine"))
                .andExpect(model().attribute("error", "La instalación ya está reservada a esa hora"))
                .andExpect(model().attribute("facility", PADEL))
                .andExpect(model().attribute("time", LocalTime.of(18, 0)));
        verify(bookingService).findPartners(List.of("33333333P"));
    }

    @Test
    void losFallosDeCadaMiembroSeMuestranJuntoASuDni() throws Exception {
        when(bookingService.book(anyLong(), any())).thenThrow(new BookingMembersException(List.of(
                new MemberProblem(null, "noPass", List.of("Pistas de Pádel")),
                new MemberProblem("33333333P", "noPass", List.of("Pistas de Pádel")),
                new MemberProblem("33333333P", "tooSoon", List.of("Pistas de Pádel", "20-11-2026", LocalTime.of(20, 0))),
                new MemberProblem("99999999X", "notFound", List.of()))));

        mockMvc.perform(post("/my-bookings").session(sesionCliente).header("Accept-Language", "es")
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333P", "99999999X"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error",
                        "No se ha hecho la reserva: algunos miembros del grupo no cumplen los requisitos. Revisa la lista del grupo."))
                .andExpect(model().attribute("ownProblems", List.of("No tienes ningún bono sin usar para Pistas de Pádel")))
                .andExpect(model().attribute("partnerProblems", Map.of(
                        "33333333P", List.of("No tiene ningún bono sin usar para Pistas de Pádel",
                                "Ya tiene una reserva en Pistas de Pádel el 20-11-2026 a las 20:00: deben pasar al menos 24 horas"),
                        "99999999X", List.of("Ya no es un socio activo"))));
    }

    @Test
    void anadirUnCompaneroPorDniLoSumaAlGrupoSinReservar() throws Exception {
        when(bookingService.findPartner(CLIENT_ID, "44444444a"))
                .thenReturn(new PartnerDto(5, "44444444A", "Dario Lara Cano"));

        mockMvc.perform(post("/my-bookings/partners").session(sesionCliente)
                        .param("facilityId", "6").param("date", "2026-11-20").param("time", "18:00")
                        .param("partnerNifs", "33333333P").param("nif", "44444444a"))
                .andExpect(status().isOk())
                .andExpect(view().name("bookings/mine"))
                .andExpect(model().attribute("time", LocalTime.of(18, 0)));

        verify(bookingService).findPartners(List.of("33333333P", "44444444A"));
        verify(bookingService, never()).book(anyLong(), any());
    }

    @Test
    void siElDniNoEsDeUnSocioSeAvisaYElGrupoNoCambia() throws Exception {
        when(bookingService.findPartner(CLIENT_ID, "99999999X"))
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
    void quitarUnCompaneroLoSacaDelGrupo() throws Exception {
        mockMvc.perform(post("/my-bookings/partners").session(sesionCliente)
                        .param("facilityId", "6").param("date", "2026-11-20")
                        .param("partnerNifs", "33333333P", "44444444A").param("remove", "33333333P"))
                .andExpect(status().isOk());

        verify(bookingService).findPartners(List.of("44444444A"));
        verify(bookingService, never()).findPartner(anyLong(), any());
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
