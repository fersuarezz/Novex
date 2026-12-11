package giis.ips.controller.ticket;

import giis.ips.config.ClockConfig;
import giis.ips.config.WebConfig;
import giis.ips.controller.profile.ProfileController;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketFilter;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.security.ProfileSession;
import giis.ips.security.LoginInterceptor;
import giis.ips.security.LoginSettings;
import giis.ips.security.RoleInterceptor;
import giis.ips.service.employee.EmployeeService;
import giis.ips.service.facility.FacilityService;
import giis.ips.service.ticket.TicketService;
import giis.ips.service.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {TicketController.class, ProfileController.class})
@Import({WebConfig.class, RoleInterceptor.class, LoginInterceptor.class, LoginSettings.class, ProfileSession.class, ClockConfig.class})
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private FacilityService facilityService;

    @MockitoBean
    private EmployeeService employeeService;

    // Sin perfil elegido, la sesión usa al primer administrador
    private final UserDto admin = new UserDto(1, "Laura", "García López", true);

    @BeforeEach
    void setUp() throws NotFoundException {
        when(userService.listActiveUsers()).thenReturn(List.of(admin));
        when(userService.changeToUser(1)).thenReturn(admin);
        when(userService.getRoles(1)).thenReturn(Set.of(Role.ADMIN));
    }

    private void detalle(TicketStatus status, Long assigneeId) throws NotFoundException {
        detalle(status, assigneeId, List.of());
    }

    private void detalle(TicketStatus status, Long assigneeId, List<UserDto> asignables) throws NotFoundException {
        TicketDto ticket = new TicketDto(3L, TicketType.INCIDENT, status, LocalDate.of(2026, 10, 12), null, 5L, assigneeId);
        when(ticketService.getEventsFromTicket(1L, 3L))
                .thenReturn(new TicketDetailDto(ticket, "Piscina", List.of(), Map.of(), asignables));
    }

    // --- Listado paginado ---

    private void listado(Pageable pedida) {
        TicketDto ticket = new TicketDto(3L, TicketType.INCIDENT, TicketStatus.ASSIGNED, LocalDate.of(2026, 10, 12), null, 5L, 1L);
        when(ticketService.getTicketsPageVisibleTo(eq(1L), any(TicketFilter.class), eq(pedida)))
                .thenReturn(new PageImpl<>(List.of(ticket), pedida, 1));
    }

    @Test
    void laPaginaDeLaUrlEmpiezaEnUno() throws Exception {
        listado(PageRequest.of(1, 25)); // ?page=2 → índice 1 en Spring

        mockMvc.perform(get("/tickets").param("page", "2").param("size", "25"))
                .andExpect(status().isOk());

        verify(ticketService).getTicketsPageVisibleTo(1L, TicketFilter.none(), PageRequest.of(1, 25));
    }

    // --- Detalle ---

    @Test
    void elAsignadoVeLasAccionesDeAsignado() throws Exception {
        detalle(TicketStatus.ASSIGNED, 1L);

        mockMvc.perform(get("/tickets/3"))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/events"))
                .andExpect(model().attribute("isAssignee", true))
                .andExpect(model().attribute("ticketStatus", TicketStatus.ASSIGNED));
    }

    // --- Cerrar ---

    @Test
    void cerrarRedirigeAlDetalle() throws Exception {
        mockMvc.perform(post("/tickets/3/close").param("comment", "Arreglado"))
                .andExpect(redirectedUrl("/tickets/3"));

        verify(ticketService).close(1L, 3L, "Arreglado");
    }

    @Test
    void cerrarSinComentarioVuelveAlDetalleSinCerrar() throws Exception {
        detalle(TicketStatus.ASSIGNED, 1L);

        mockMvc.perform(post("/tickets/3/close").param("comment", " "))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/events"))
                .andExpect(model().attributeHasFieldErrors("dto", "comment"));

        verify(ticketService, never()).close(anyLong(), anyLong(), any());
    }

    // --- Solicitar información ---

    @Test
    void solicitarInfoRedirigeAlDetalle() throws Exception {
        mockMvc.perform(post("/tickets/3/request-info").param("comment", "¿Qué vestuario?"))
                .andExpect(redirectedUrl("/tickets/3"));

        verify(ticketService).requestInfo(1L, 3L, "¿Qué vestuario?");
    }

    @Test
    void solicitarInfoSinComentarioVuelveAlDetalleSinSolicitar() throws Exception {
        detalle(TicketStatus.ASSIGNED, 1L);

        mockMvc.perform(post("/tickets/3/request-info").param("comment", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/events"))
                .andExpect(model().attributeHasFieldErrors("dto", "comment"));

        verify(ticketService, never()).requestInfo(anyLong(), anyLong(), any());
    }

    // --- Gestión del administrador ---

    private MockHttpSession sesionDeEmpleado() throws Exception {
        when(userService.getRoles(1)).thenReturn(Set.of(Role.EMPLOYEE));
        MockHttpSession sesion = new MockHttpSession();
        mockMvc.perform(post("/profile/change").param("userId", "1").session(sesion))
                .andExpect(status().is3xxRedirection());
        return sesion;
    }

    @Test
    void adminReasignaConErrorDeNegocioMuestraElErrorEnElDetalle() throws Exception {
        doThrow(new ValidationException("ticket.sameAssignee")).when(ticketService).adminReassign(1L, 3L, 7L);

        mockMvc.perform(post("/tickets/3/admin/reassign").param("assigneeId", "7"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attribute("errorKey", "error.ticket.sameAssignee"));
    }

    @Test
    void adminDejaSinAsignarConLaOpcionVacia() throws Exception {
        mockMvc.perform(post("/tickets/3/admin/reassign").param("assigneeId", ""))
                .andExpect(redirectedUrl("/tickets/3"));

        verify(ticketService).adminReassign(1L, 3L, null);
    }

    @Test
    void adminCambiaElEstadoYVuelveAlDetalle() throws Exception {
        mockMvc.perform(post("/tickets/3/admin/status").param("status", "CLOSED"))
                .andExpect(redirectedUrl("/tickets/3"));

        verify(ticketService).adminChangeStatus(1L, 3L, TicketStatus.CLOSED);
    }

    @Test
    void adminCambiaElEstadoConErrorDeNegocioMuestraElErrorEnElDetalle() throws Exception {
        doThrow(new ValidationException("ticket.alreadyClosed"))
                .when(ticketService).adminChangeStatus(1L, 3L, TicketStatus.ASSIGNED);

        mockMvc.perform(post("/tickets/3/admin/status").param("status", "ASSIGNED"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attribute("errorKey", "error.ticket.alreadyClosed"));
    }

    // --- Órdenes de reparación ---

    @Test
    void abrirOrdenVuelveAlDetalleSinMensaje() throws Exception {
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 10, 10, 0);
        when(ticketService.openRepairOrder(1L, 3L, inicio, 4, "Cambiar el cristal")).thenReturn(2);

        mockMvc.perform(post("/tickets/3/repair")
                        .param("startsAt", "2026-11-10T10:00")
                        .param("estimatedHours", "4")
                        .param("actions", "Cambiar el cristal"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attributeCount(0));
    }

    @Test
    void abrirOrdenConErrorDeNegocioMuestraElErrorEnElDetalle() throws Exception {
        when(ticketService.openRepairOrder(anyLong(), anyLong(), any(), any(), any()))
                .thenThrow(new ValidationException("repair.alreadyOpen"));

        mockMvc.perform(post("/tickets/3/repair")
                        .param("startsAt", "2026-11-10T10:00")
                        .param("estimatedHours", "4")
                        .param("actions", "Cambiar el cristal"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attribute("errorKey", "error.repair.alreadyOpen"));
    }

    @Test
    void ampliarOrdenVuelveAlDetalleSinMensaje() throws Exception {
        when(ticketService.extendRepairOrder(1L, 3L, 6)).thenReturn(3);

        mockMvc.perform(post("/tickets/3/repair/extend").param("estimatedHours", "6"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attributeCount(0));
    }

    @Test
    void previsualizarAbrirOrdenDevuelveCuantasSeCancelan() throws Exception {
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 10, 10, 0);
        when(ticketService.previewOpenRepairOrder(1L, 3L, inicio, 4, "Cambiar el cristal")).thenReturn(5);

        mockMvc.perform(post("/tickets/3/repair/preview")
                        .param("startsAt", "2026-11-10T10:00")
                        .param("estimatedHours", "4")
                        .param("actions", "Cambiar el cristal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelled").value(5));
    }

    @Test
    void previsualizarAbrirOrdenConErrorDeNegocioDa422() throws Exception {
        when(ticketService.previewOpenRepairOrder(anyLong(), anyLong(), any(), any(), any()))
                .thenThrow(new ValidationException("repair.alreadyOpen"));

        mockMvc.perform(post("/tickets/3/repair/preview")
                        .param("startsAt", "2026-11-10T10:00")
                        .param("estimatedHours", "4")
                        .param("actions", "Cambiar el cristal"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void previsualizarAmpliarOrdenDevuelveCuantasSeCancelan() throws Exception {
        when(ticketService.previewExtendRepairOrder(1L, 3L, 6)).thenReturn(2);

        mockMvc.perform(post("/tickets/3/repair/extend/preview").param("estimatedHours", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancelled").value(2));
    }

    @Test
    void previsualizarAmpliarOrdenConErrorDeNegocioDa422() throws Exception {
        when(ticketService.previewExtendRepairOrder(1L, 3L, 2)).thenThrow(new ValidationException("repair.mustExtend"));

        mockMvc.perform(post("/tickets/3/repair/extend/preview").param("estimatedHours", "2"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void ampliarOrdenConErrorDeNegocioMuestraElErrorEnElDetalle() throws Exception {
        when(ticketService.extendRepairOrder(1L, 3L, 2)).thenThrow(new ValidationException("repair.mustExtend"));

        mockMvc.perform(post("/tickets/3/repair/extend").param("estimatedHours", "2"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attribute("errorKey", "error.repair.mustExtend"));
    }

    @Test
    void cerrarOrdenVuelveAlDetalle() throws Exception {
        mockMvc.perform(post("/tickets/3/repair/close"))
                .andExpect(redirectedUrl("/tickets/3"));

        verify(ticketService).closeRepairOrder(1L, 3L);
    }

    @Test
    void cerrarOrdenConErrorDeNegocioMuestraElErrorEnElDetalle() throws Exception {
        doThrow(new ValidationException("repair.notOpen")).when(ticketService).closeRepairOrder(1L, 3L);

        mockMvc.perform(post("/tickets/3/repair/close"))
                .andExpect(redirectedUrl("/tickets/3"))
                .andExpect(flash().attribute("errorKey", "error.repair.notOpen"));
    }

    @Test
    void sinParametrosPideLaPrimeraPaginaConElTamanoPorDefecto() throws Exception {
        listado(PageRequest.of(0, 10));

        mockMvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(view().name("tickets/index"))
                .andExpect(model().attributeExists("tickets", "ticketPage", "pageSizes"));
    }

    @Test
    void elDetallePasaLosEmpleadosAsignablesQueDevuelveElServicio() throws Exception {
        List<UserDto> asignables = List.of(new UserDto(7L, "Ana", "Pérez", true));
        detalle(TicketStatus.ASSIGNED, 20L, asignables);

        mockMvc.perform(get("/tickets/3"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("assigneeId", 20L))
                .andExpect(model().attribute("employees", asignables))
                .andExpect(model().attribute("ticketStatuses", TicketStatus.values()))
                .andExpect(model().attribute("currentRoles", Set.of("ADMIN")));
    }
}
