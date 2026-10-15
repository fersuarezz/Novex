package giis.ips.service.ticket;

import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.domain.model.ticket.event.TicketEventType;
import giis.ips.domain.model.user.Role;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.pool.PoolMeasurementDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TicketServiceImplTest {
    @Mock private TicketDao ticketDao;
    @Mock private TicketEventDao ticketEventDao;
    @Mock private UserDao userDao;
    @Mock private FacilityDao facilityDao;
    @Mock private PoolMeasurementDao poolDao;
    @Mock private WorkdayDao workdayDao;
    @Mock private AbsenceRequestDao absenceDao;
    private TicketService service;

    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", Role.EMPLOYEE, true);
    private final UserDto marta = new UserDto(3, "Marta", "Sánchez Díaz", Role.EMPLOYEE, true);
    private final FacilityDto piscina = new FacilityDto(5L, "Piscina", FacilityType.POOL, null);

    @BeforeEach
    void setUp(){
        service = new TicketServiceImpl(ticketDao, ticketEventDao, userDao, facilityDao, poolDao, workdayDao, absenceDao);
        lenient().when(facilityDao.getAll()).thenReturn(List.of(piscina));
        lenient().when(ticketDao.assignTo(anyLong(), anyLong())).thenReturn(1);
    }

    private static TicketDto ticket(long id, TicketStatus status) {
        Long assigneeId = status == TicketStatus.OPEN ? null : 20L;
        return new TicketDto(id, TicketType.INCIDENT, status, LocalDate.of(2026, 10, 12), null, 5L, assigneeId);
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

    private static WorkdayDto jornada(UserDto empleado, Set<DayOfWeek> dias) {
        return new WorkdayDto(null, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                LocalTime.of(8, 0), dias, empleado.id());
    }

    private void trabajanTodosLosDias(UserDto... empleados) {
        when(userDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleados));
        lenient().when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(Stream.of(empleados)
                .map(e -> jornada(e, EnumSet.allOf(DayOfWeek.class)))
                .toList());
    }

    private void creadoPor(long employeeId) {
        lenient().when(ticketEventDao.getCreationEvent(3L)).thenReturn(Optional.of(
                new TicketEventDto(1L, TicketEventType.CREATED, null, TicketStatus.OPEN, "Desc",
                        LocalDateTime.of(2026, 10, 12, 9, 0), 3L, employeeId, null, null, null)));
    }

    // ---------- Reportar ----------

    @Test
    void reportaTicketQueNoExiste() throws Exception {
        permiteCrearTicket();

        long id = service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        assertEquals(1L, id);
        verify(ticketDao).create(TicketType.INCIDENT, 5L);
        verify(ticketEventDao).newCreated(1L, 9L, "Desc", null);
        verify(ticketEventDao, never()).newReported(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void reportaTicketQueYaExiste() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(true);

        long id = service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", 7L));

        assertEquals(3L, id);
        verify(ticketEventDao).newReported(3L, 10L, TicketStatus.ASSIGNED, "Desc", 7L);
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
    }

    @Test
    void reportaTicketNuevoLoAsignaAlEmpleadoConMenosAsignaciones() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado, marta);   // empleado es el primero: menos tickets abiertos

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 2L);
        verify(ticketEventDao).newAssigned(1L, null, TicketStatus.OPEN, null, 2L);
    }

    @Test
    void reportaTicketNuevoSinEmpleadosDisponiblesLoDejaAbierto() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias();

        long id = service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        assertEquals(1L, id);
        verify(ticketEventDao).newCreated(1L, 9L, "Desc", null);
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(anyLong(), any(), any(), any(), anyLong());
    }

    @Test
    void noSeAsignaAEmpleadosQueNoTrabajanHoyNiManana() throws Exception {
        permiteCrearTicket();
        when(userDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, EnumSet.noneOf(DayOfWeek.class)),   // contrato vigente pero ningún día laborable
                jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    @Test
    void noSeAsignaAEmpleadosConAusenciaAprobada() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado, marta);
        lenient().when(absenceDao.hasApprovedCovering(eq(2L), any())).thenReturn(true);

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    @Test
    void seAsignaAEmpleadosQueSoloTrabajanManana() throws Exception {
        permiteCrearTicket();
        when(userDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class)))
                .thenReturn(List.of())                                                       // hoy
                .thenReturn(List.of(jornada(empleado, EnumSet.allOf(DayOfWeek.class))));    // mañana

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 2L);
    }

    @Test
    void reportaTicketQueYaExisteNoLoReasigna() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));

        service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(userDao, never()).getWorkingOnFacilityOrderedByOpenedTickets(anyLong());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(anyLong(), any(), any(), any(), anyLong());
    }

    @Test
    void reportaTicketQueYaExisteSinAsignarLoAsigna() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.OPEN)));
        trabajanTodosLosDias(empleado);

        service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketEventDao).newReported(3L, 10L, TicketStatus.OPEN, "Desc", null);
        verify(ticketDao).assignTo(3L, 2L);
        verify(ticketEventDao).newAssigned(3L, null, TicketStatus.OPEN, null, 2L);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void siAlAsignarNoSeModificaExactamenteUnaFilaFallaConIllegalState(int filas) {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);
        when(ticketDao.assignTo(1L, 2L)).thenReturn(filas);

        assertThrows(IllegalStateException.class, () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null)));

        verify(ticketEventDao, never()).newAssigned(anyLong(), any(), any(), any(), anyLong());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void noSeReportaSinDescripcion(String descripcion) {
        permiteCrearTicket();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, descripcion, null)));

        assertEquals("ticket.descriptionRequired", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
        verify(ticketEventDao, never()).newReported(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void noSeReportaSinTipo() {
        permiteCrearTicket();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(null, 5L, "Desc", null)));

        assertEquals("ticket.typeRequired", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
    }

    @Test
    void noSeReportaEnInstalacionQueNoExiste() {
        permiteCrearTicket();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 99L, "Desc", null)));

        assertEquals("ticket.facilityNotFound", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
        verify(ticketEventDao, never()).newReported(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void reportaTicketConMedicionDeLaInstalacion() throws Exception {
        permiteCrearTicket();
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(true);

        long id = service.report(9L, new NewTicketDto(TicketType.WATER_QUALITY, 5L, "Desc", 7L));

        assertEquals(1L, id);
        verify(ticketEventDao).newCreated(1L, 9L, "Desc", 7L);
    }

    @Test
    void noSeReportaConMedicionQueNoEsDeLaInstalacion() {
        permiteCrearTicket();
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(false);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.WATER_QUALITY, 5L, "Desc", 7L)));

        assertEquals("ticket.poolMeasurementNotFound", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(anyLong(), anyLong(), any(), any());
        verify(ticketEventDao, never()).newReported(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void sinMedicionNoSeConsultaLaMedicion() throws Exception {
        permiteCrearTicket();

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(poolDao, never()).belongsToFacility(anyLong(), anyLong());
    }

    // ---------- Usuarios del historial ----------

    @Test
    void detalleDevuelveAutoresYAsignadosSinRepetir() throws Exception {
        UserDto marta = new UserDto(3, "Marta", "Sánchez Díaz", Role.EMPLOYEE, true);
        UserDto laura = new UserDto(1, "Laura", "García López", Role.ADMIN, true);
        when(userDao.getById(2L)).thenReturn(Optional.of(empleado));
        when(userDao.getById(3L)).thenReturn(Optional.of(marta));
        when(userDao.getById(1L)).thenReturn(Optional.of(laura));
        ticketVisible(TicketStatus.ASSIGNED);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(
                evento(TicketEventType.CREATED, 2L, null, null),
                evento(TicketEventType.ASSIGNED, 2L, 1L, 3L),
                evento(TicketEventType.COMMENTED, 3L, null, null)));

        Map<Long, UserDto> usuarios = service.getEventsFromTicket(9L, 3L).users();

        assertEquals(Map.of(1L, laura, 2L, empleado, 3L, marta), usuarios);
        verify(userDao, times(1)).getById(2L);
        verify(userDao, times(1)).getById(3L);
    }

    @Test
    void detalleIgnoraEventosSinAutorYUsuariosInexistentes() throws Exception {
        when(userDao.getById(99L)).thenReturn(Optional.empty());
        ticketVisible(TicketStatus.ASSIGNED);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(
                evento(TicketEventType.STATUS_CHANGED, null, null, null),
                evento(TicketEventType.COMMENTED, 99L, null, null)));

        assertTrue(service.getEventsFromTicket(9L, 3L).users().isEmpty());
    }

    private static TicketEventDto evento(TicketEventType tipo, Long actorId, Long previousAssigneeId, Long newAssigneeId) {
        return new TicketEventDto(1L, tipo, null, null, null, LocalDateTime.of(2026, 10, 12, 9, 0),
                3L, actorId, previousAssigneeId, newAssigneeId, null);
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

        ValidationException e = assertThrows(ValidationException.class, () -> service.comment(9L, 3L, comentario));

        assertEquals("ticket.commentRequired", e.getKey());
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

        TicketDetailDto detalle = service.getEventsFromTicket(9L, 3L);

        assertEquals(visible, detalle.ticket());
        assertEquals(eventos, detalle.events());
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
