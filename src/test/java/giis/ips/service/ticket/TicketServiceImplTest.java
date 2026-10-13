package giis.ips.service.ticket;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.domain.model.ticket.event.TicketEventType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TicketServiceImplTest {
    @Mock private TicketDao ticketDao;
    @Mock private TicketEventDao ticketEventDao;
    private TicketService service;

    @BeforeEach
    void setUp(){
        service = new TicketServiceImpl(ticketDao, ticketEventDao);
    }

    private static TicketDto ticket(long id, TicketStatus status) {
        return new TicketDto(id, TicketType.INCIDENT, status, LocalDate.of(2026, 10, 12), null, 5L, 20L);
    }

    private void permiteCrearTicket() {
        lenient().when(ticketDao.create(any(), anyLong())).thenReturn(1L);
        lenient().when(ticketDao.fetchTicket(1L)).thenReturn(Optional.of(ticket(1L, TicketStatus.OPEN)));
    }

    private void ticketVisible(TicketStatus status) {
        TicketDto dto = ticket(3L, status);
        lenient().when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(dto));
        lenient().when(ticketDao.fetchVisibleTo(9L)).thenReturn(List.of(dto));
    }

    private void creadoPor(long employeeId) {
        lenient().when(ticketEventDao.getCreationEvent(3L)).thenReturn(Optional.of(
                new TicketEventDto(1L, TicketEventType.CREATED, null, TicketStatus.OPEN, "Desc",
                        LocalDateTime.of(2026, 10, 12, 9, 0), 3L, employeeId, null, null, null)));
    }

    // ---------- Reportar ----------

    @Test
    void reportaTicketQueNoExiste(){
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L)).thenReturn(Optional.empty());
        when(ticketDao.create(TicketType.INCIDENT, 5L)).thenReturn(1L);
        when(ticketDao.fetchTicket(1L)).thenReturn(Optional.of(
                new TicketDto(1L, TicketType.INCIDENT, TicketStatus.OPEN,
                        LocalDate.of(2026, 10, 12), null, 5L, null)));

        long id = service.report(9L, TicketType.INCIDENT, 5L, "Desc", null);

        assertEquals(1L, id);
        verify(ticketEventDao).newCreated(1L, 9L, "Desc", null);
        verify(ticketEventDao, never()).newReported(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void reportaTicketQueYaExiste(){
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));

        long id = service.report(10L, TicketType.INCIDENT, 5L, "Desc", 7L);

        assertEquals(3L, id);
        verify(ticketEventDao).newReported(3L, 10L, TicketStatus.ASSIGNED, "Desc", 7L);
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
    }

    @Test
    void reportaTicketNuevoLoAsignaAutomaticamente() throws Exception {
        when(ticketDao.create(TicketType.INCIDENT, 5L)).thenReturn(1L);
        when(ticketDao.fetchTicket(1L)).thenReturn(Optional.of(ticket(1L, TicketStatus.OPEN)));

        service.report(9L, TicketType.INCIDENT, 5L, "Desc", null);

        verify(ticketDao).assignTo(eq(1L), anyLong());
    }

    @Test
    void reportaTicketQueYaExisteNoLoReasigna() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));

        service.report(10L, TicketType.INCIDENT, 5L, "Desc", null);

        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void noSeReportaSinDescripcion(String descripcion) {
        permiteCrearTicket();

        assertThrows(ApplicationException.class, () -> service.report(9L, TicketType.INCIDENT, 5L, descripcion, null));

        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
        verify(ticketEventDao, never()).newReported(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void noSeReportaSinTipo() {
        permiteCrearTicket();

        assertThrows(ApplicationException.class, () -> service.report(9L, null, 5L, "Desc", null));

        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
    }

    // ---------- Comentar ----------

    @Test
    void comentaUnPendingResponse() throws Exception {
        ticketVisible(TicketStatus.PENDING_RESPONSE);
        creadoPor(9L);

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(3L, 9L, TicketStatus.PENDING_RESPONSE, TicketStatus.ASSIGNED, "Desc");
        verify(ticketDao).changeStatus(3L, TicketStatus.ASSIGNED);
    }

    @Test
    void comentaUnPendingResponseQueNoEsSuyoNoCambiaElEstado() throws Exception {
        ticketVisible(TicketStatus.PENDING_RESPONSE);
        creadoPor(10L);   // lo creó otro, comenta el 9

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(3L, 9L, TicketStatus.PENDING_RESPONSE, TicketStatus.PENDING_RESPONSE, "Desc");
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = "PENDING_RESPONSE", mode = EnumSource.Mode.EXCLUDE)
    void comentaUnNoPendingResponseNoCambiaElEstado(TicketStatus estado) throws Exception {
        ticketVisible(estado);
        creadoPor(9L);

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(3L, 9L, estado, estado, "Desc");
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @Test
    void comentaTicketPropioAunqueEsteAsignadoAOtro() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);   // asignado al 20, comenta el 9
        creadoPor(9L);

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(eq(3L), eq(9L), any(), any(), eq("Desc"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void noSeGuardaUnComentarioVacio(String comentario) {
        ticketVisible(TicketStatus.PENDING_RESPONSE);

        assertThrows(ApplicationException.class, () -> service.comment(9L, 3L, comentario));

        verify(ticketEventDao, never()).newCommented(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void comentaTicketQueNoExiste() {
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.empty());

        NotFoundException e = assertThrows(NotFoundException.class, () -> service.comment(9L, 3L, "Hola"));

        assertEquals("notFound", e.getKey());
        verify(ticketEventDao, never()).newCommented(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void comentaTicketForbidden() {
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(ticketDao.fetchVisibleTo(9L)).thenReturn(List.of(ticket(4L, TicketStatus.OPEN)));

        ForbiddenException e = assertThrows(ForbiddenException.class, () -> service.comment(9L, 3L, "Hola"));

        assertEquals("forbidden", e.getKey());
        verify(ticketEventDao, never()).newCommented(anyLong(), anyLong(), any(), any(), any());
    }

    // ---------- Consultar eventos ----------

    @Test
    void fetchEventosDeTicketVisible() throws Exception {
        TicketDto visible = ticket(3L, TicketStatus.OPEN);
        List<TicketEventDto> eventos = List.of(new TicketEventDto(1L, TicketEventType.CREATED, null, TicketStatus.OPEN,
                "Desc", LocalDateTime.of(2026, 10, 12, 9, 0), 3L, 9L, null, null, null));
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(visible));
        when(ticketDao.fetchVisibleTo(9L)).thenReturn(List.of(visible));
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(eventos);

        assertEquals(eventos, service.getEventsFromTicket(9L, 3L));
    }

    @Test
    void fetchEventosTicketQueNoExiste() {
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getEventsFromTicket(9L, 3L));
        verify(ticketEventDao, never()).getLinkedTo(anyLong());
    }

    @Test
    void fetchEventosForbidden() {
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(ticketDao.fetchVisibleTo(9L)).thenReturn(List.of());

        assertThrows(ForbiddenException.class, () -> service.getEventsFromTicket(9L, 3L));
        verify(ticketEventDao, never()).getLinkedTo(anyLong());
    }
}
