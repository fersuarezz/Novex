package giis.ips.service.ticket;

import giis.ips.config.ClubHours;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.audit.AuditAction;
import giis.ips.domain.model.audit.AuditActor;
import giis.ips.domain.model.audit.AuditDetails;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.audit.AuditLog;
import giis.ips.service.booking.BookingService;
import giis.ips.service.course.CourseService;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.pool.PoolMeasurementDao;
import giis.ips.service.rental.RentalService;
import giis.ips.service.repair.RepairOrderDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Complementa a {@link TicketServiceImplTest} con lo que allí no se comprueba: la auditoría (acción, actor y datos
 * exactos), los «no encontrado» de las incidencias que desaparecen y los límites de las horas de reparación.
 */
@ExtendWith(MockitoExtension.class)
class TicketServiceImplMutationTest {

    private static final LocalDateTime LUNES_10H = LocalDateTime.of(2026, 10, 12, 10, 0);
    private static final LocalDateTime FIN_ORDEN = LUNES_10H.plusHours(4);
    private static final String CARLOS = "Carlos Martínez Ruiz";
    private static final String LUIS = "Luis Gómez";

    @Mock private AuditLog auditLog;
    @Mock private TicketDao ticketDao;
    @Mock private TicketEventDao ticketEventDao;
    @Mock private UserDao userDao;
    @Mock private EmployeeDao employeeDao;
    @Mock private FacilityDao facilityDao;
    @Mock private PoolMeasurementDao poolDao;
    @Mock private WorkdayDao workdayDao;
    @Mock private AbsenceRequestDao absenceDao;
    @Mock private RepairOrderDao repairOrderDao;
    @Mock private BookingService bookingService;
    @Mock private CourseService courseService;
    @Mock private RentalService rentalService;
    private TicketService service;

    private final UserDto carlos = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto luis = new UserDto(20, "Luis", "Gómez", true);

    @BeforeEach
    void setUp() {
        service = servicioA(LUNES_10H);
        lenient().when(facilityDao.exists(5L)).thenReturn(true);
        lenient().when(facilityDao.getById(5L)).thenReturn(Optional.of(
                new FacilityDto(5L, "Piscina", new FacilityTypeDto("POOL", BookType.INDIVIDUAL), 20, null)));
        lenient().when(userDao.getById(2L)).thenReturn(Optional.of(carlos));
        lenient().when(userDao.getById(20L)).thenReturn(Optional.of(luis));
        lenient().when(ticketDao.assignTo(anyLong(), anyLong())).thenReturn(1);
        lenient().when(ticketDao.changeStatus(anyLong(), any())).thenReturn(1);
    }

    private TicketService servicioA(LocalDateTime ahora) {
        Clock clock = Clock.fixed(ahora.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        return new TicketServiceImpl(ticketDao, ticketEventDao, userDao, employeeDao, facilityDao, poolDao, workdayDao,
                absenceDao, repairOrderDao, bookingService, courseService,
                new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), rentalService, clock, auditLog);
    }

    private static TicketDto ticket(long id, TicketStatus status, Long assigneeId) {
        return new TicketDto(id, TicketType.INCIDENT, status, LocalDate.of(2026, 10, 12), null, 5L, assigneeId);
    }

    private void asignadoA(long employeeId, TicketStatus status) {
        lenient().when(ticketDao.isAssignedTo(3L, employeeId)).thenReturn(true);
        lenient().when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(ticket(3L, status, employeeId)));
    }

    private void existeTicket(TicketStatus status, Long assigneeId) {
        lenient().when(userDao.isAdmin(1L)).thenReturn(true);
        lenient().when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(ticket(3L, status, assigneeId)));
    }

    private void trabajaCarlosTodosLosDias() {
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(carlos));
        lenient().when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                new WorkdayDto(null, WorkdayType.FULL_TIME, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                        LocalTime.of(8, 0), EnumSet.allOf(DayOfWeek.class), carlos.id())));
    }

    private static RepairOrderDto orden(long id, int horas, LocalDateTime inicio, LocalDateTime fin) {
        return new RepairOrderDto(id, 3L, 5L, 9L, "Cambiar el cristal", horas, inicio, inicio, fin, null, null);
    }

    private void ordenEnCurso() {
        lenient().when(repairOrderDao.findUnfinishedByTicket(3L, LUNES_10H))
                .thenReturn(Optional.of(orden(7L, 4, LUNES_10H, FIN_ORDEN)));
    }

    private void auditado(AuditActor actor, AuditAction accion, AuditDetails detalles) {
        verify(auditLog).record(actor, accion, 3L, detalles);
    }

    private static AuditDetails asignacion(String anterior, Long anteriorId, String nuevo, Long nuevoId) {
        return AuditDetails.of("previousAssignee", anterior, "previousAssigneeId", anteriorId,
                "newAssignee", nuevo, "newAssigneeId", nuevoId);
    }

    // ---------- Auditoría de reportes y asignaciones ----------

    @Test
    void reportarAuditaElReporteConSusDatosYLaAsignacionAutomaticaConNombres() throws Exception {
        when(ticketDao.create(TicketType.INCIDENT, 5L)).thenReturn(1L);
        when(ticketDao.fetchTicket(1L)).thenReturn(Optional.of(ticket(1L, TicketStatus.OPEN, null)));
        trabajaCarlosTodosLosDias();

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Cristal roto", null));

        verify(auditLog).record(AuditActor.user(9L), AuditAction.TICKET_REPORTED, 1L, AuditDetails.of(
                "type", TicketType.INCIDENT, "facility", "Piscina", "description", "Cristal roto",
                "addedToExisting", false));
        verify(auditLog).record(AuditActor.SYSTEM, AuditAction.TICKET_ASSIGNED, 1L,
                asignacion(null, null, CARLOS, 2L));
    }

    @Test
    void reportarSobreUnaExistenteAuditaQueSeAnadioAlExistente() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED, 20L)));
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(true);

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Sigue roto", 7L));

        auditado(AuditActor.user(9L), AuditAction.TICKET_REPORTED, AuditDetails.of(
                "type", TicketType.INCIDENT, "facility", "Piscina", "description", "Sigue roto",
                "poolMeasurementId", 7L, "addedToExisting", true));
    }

    @Test
    void siElTicketRecienCreadoNoSeEncuentraFallaConEstadoIlegal() {
        when(ticketDao.create(TicketType.INCIDENT, 5L)).thenReturn(1L);
        when(ticketDao.fetchTicket(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Cristal roto", null)));
    }

    @Test
    void reasignarLasAbiertasDeUnEmpleadoAuditaDeQuienAQuienComoSistema() throws Exception {
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED, 20L)));
        trabajaCarlosTodosLosDias();

        service.reassignOpenTicketsOf(20L);

        auditado(AuditActor.SYSTEM, AuditAction.TICKET_ASSIGNED, asignacion(LUIS, 20L, CARLOS, 2L));
    }

    // ---------- Auditoría de comentarios, cierre e información ----------

    @Test
    void comentarAuditaElCambioDeEstadoSoloSiElReporterResponde() throws Exception {
        when(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(9L, 3L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED, 20L)));
        service.comment(9L, 3L, "Un apunte");
        auditado(AuditActor.user(9L), AuditAction.TICKET_COMMENTED, AuditDetails.of("comment", "Un apunte"));

        when(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(9L, 3L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.PENDING_RESPONSE, 20L)));
        when(ticketEventDao.isReporter(3L, 9L)).thenReturn(true);
        service.comment(9L, 3L, "Es el vestuario 2");

        auditado(AuditActor.user(9L), AuditAction.TICKET_COMMENTED, AuditDetails.of("comment", "Es el vestuario 2",
                "fromStatus", TicketStatus.PENDING_RESPONSE, "toStatus", TicketStatus.ASSIGNED));
    }

    @Test
    void cerrarAuditaElComentarioYElCambioDeEstado() throws Exception {
        asignadoA(9L, TicketStatus.PENDING_RESPONSE);

        service.close(9L, 3L, "Arreglado");

        auditado(AuditActor.user(9L), AuditAction.TICKET_CLOSED, AuditDetails.of("comment", "Arreglado",
                "fromStatus", TicketStatus.PENDING_RESPONSE, "toStatus", TicketStatus.CLOSED));
    }

    @Test
    void pedirInfoAuditaElCambioDeEstadoSoloSiCambia() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        service.requestInfo(9L, 3L, "¿Qué vestuario?");
        auditado(AuditActor.user(9L), AuditAction.TICKET_INFO_REQUESTED, AuditDetails.of("comment", "¿Qué vestuario?",
                "fromStatus", TicketStatus.ASSIGNED, "toStatus", TicketStatus.PENDING_RESPONSE));

        asignadoA(9L, TicketStatus.PENDING_RESPONSE);
        service.requestInfo(9L, 3L, "Insisto");
        auditado(AuditActor.user(9L), AuditAction.TICKET_INFO_REQUESTED, AuditDetails.of("comment", "Insisto"));
    }

    // ---------- Auditoría de acciones del administrador ----------

    @Test
    void adminReasignarAuditaLaAsignacionYLaDesasignacion() throws Exception {
        existeTicket(TicketStatus.ASSIGNED, 20L);
        trabajaCarlosTodosLosDias();
        service.adminReassign(1L, 3L, 2L);
        auditado(AuditActor.user(1L), AuditAction.TICKET_REASSIGNED, asignacion(LUIS, 20L, CARLOS, 2L));

        when(ticketDao.unAssign(3L)).thenReturn(1);
        service.adminReassign(1L, 3L, null);
        auditado(AuditActor.user(1L), AuditAction.TICKET_REASSIGNED, asignacion(LUIS, 20L, null, null));
    }

    @Test
    void adminCambiarEstadoAuditaCierreOCambioSegunElEstadoNuevo() throws Exception {
        existeTicket(TicketStatus.ASSIGNED, 20L);

        service.adminChangeStatus(1L, 3L, TicketStatus.PENDING_RESPONSE);
        auditado(AuditActor.user(1L), AuditAction.TICKET_STATUS_CHANGED, AuditDetails.of(
                "fromStatus", TicketStatus.ASSIGNED, "toStatus", TicketStatus.PENDING_RESPONSE));

        service.adminChangeStatus(1L, 3L, TicketStatus.CLOSED);
        auditado(AuditActor.user(1L), AuditAction.TICKET_CLOSED, AuditDetails.of(
                "fromStatus", TicketStatus.ASSIGNED, "toStatus", TicketStatus.CLOSED));
    }

    // ---------- Órdenes de reparación ----------

    @Test
    void abrirOrdenAuditaLosDatosConFechasEnMinutosYLasCancelaciones() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        LocalDateTime ahora = LUNES_10H.plusSeconds(30);
        service = servicioA(ahora);
        when(repairOrderDao.insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any())).thenReturn(7L);
        when(bookingService.cancelBookingsForRepair(5L, ahora, ahora.plusHours(1))).thenReturn(2);
        when(courseService.countSessionsAffectedByRepair(5L, ahora, ahora.plusHours(1))).thenReturn(3);
        when(rentalService.cancelForRepair(5L, 3L, ahora, ahora.plusHours(1))).thenReturn(4);

        service.openRepairOrder(9L, 3L, LUNES_10H, 1, "Cambiar el cristal");

        auditado(AuditActor.user(9L), AuditAction.REPAIR_ORDER_OPENED, AuditDetails.of(
                "facility", "Piscina", "repairActions", "Cambiar el cristal",
                "start", LUNES_10H, "end", LUNES_10H.plusHours(1), "hours", 1,
                "cancelledBookings", 2, "cancelledSessions", 3, "cancelledRentals", 4));
    }

    @Test
    void ampliarOrdenAuditaLosDatosYNoSeChocaConSuPropiaOrden() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        LocalDateTime nuevoFin = LUNES_10H.plusHours(6);
        when(repairOrderDao.findBlockingBetween(5L, FIN_ORDEN, nuevoFin))
                .thenReturn(List.of(orden(7L, 4, LUNES_10H, FIN_ORDEN)));
        when(repairOrderDao.extend(7L, 6, nuevoFin, LUNES_10H)).thenReturn(1);
        when(bookingService.cancelBookingsForRepair(5L, FIN_ORDEN, nuevoFin)).thenReturn(1);
        when(courseService.countSessionsAffectedByExtension(5L, FIN_ORDEN, nuevoFin)).thenReturn(2);
        when(rentalService.cancelForRepair(5L, 3L, FIN_ORDEN, nuevoFin)).thenReturn(3);

        service.extendRepairOrder(9L, 3L, 6);

        auditado(AuditActor.user(9L), AuditAction.REPAIR_ORDER_EXTENDED, AuditDetails.of(
                "facility", "Piscina", "previousHours", 4, "hours", 6,
                "previousEnd", FIN_ORDEN, "end", nuevoFin,
                "cancelledBookings", 1, "cancelledSessions", 2, "cancelledRentals", 3));
    }

    @Test
    void cerrarOrdenAuditaLasFechasDeLaOrden() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        when(repairOrderDao.close(7L, 9L, LUNES_10H)).thenReturn(1);

        service.closeRepairOrder(9L, 3L);

        auditado(AuditActor.user(9L), AuditAction.REPAIR_ORDER_CLOSED, AuditDetails.of(
                "facility", "Piscina", "start", LUNES_10H, "end", FIN_ORDEN));
    }

    @Test
    void laOrdenActualSeDevuelveTalCualLaEncuentraElDao() {
        RepairOrderDto orden = orden(7L, 4, LUNES_10H, FIN_ORDEN);
        when(repairOrderDao.findUnfinishedByTicket(3L, LUNES_10H)).thenReturn(Optional.of(orden));

        assertEquals(Optional.of(orden), service.getCurrentRepairOrder(3L));
    }

    @Test
    void lasHorasLimiteDeLaOrdenSonValidasYLasContiguasNo() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        when(repairOrderDao.insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any())).thenReturn(7L);
        service.openRepairOrder(9L, 3L, LUNES_10H, 1, "Cambiar el cristal");
        service.openRepairOrder(9L, 3L, LUNES_10H, 999, "Cambiar el cristal");
        verify(repairOrderDao).insert(eq(3L), anyLong(), anyLong(), any(), eq(999), any(), any(), any());

        ordenEnCurso();
        when(repairOrderDao.extend(anyLong(), anyInt(), any(), any())).thenReturn(1);
        service.extendRepairOrder(9L, 3L, 999);
        verify(repairOrderDao).extend(eq(7L), eq(999), any(), any());
        assertEquals("repair.mustExtend",
                assertThrows(ValidationException.class, () -> service.extendRepairOrder(9L, 3L, 1)).getKey());
        assertEquals("repair.invalidHours",
                assertThrows(ValidationException.class, () -> service.extendRepairOrder(9L, 3L, 1000)).getKey());
    }

    @Test
    void unaIncidenciaQueDesaparecioDaNotFoundEnTodasLasOperaciones() {
        lenient().when(ticketDao.isAssignedTo(3L, 9L)).thenReturn(true);
        lenient().when(ticketDao.fetchTicket(3L)).thenReturn(Optional.empty());

        List<Executable> operaciones = List.of(
                () -> service.close(9L, 3L, "Hecho"),
                () -> service.requestInfo(9L, 3L, "¿Qué?"),
                () -> service.openRepairOrder(9L, 3L, LUNES_10H, 1, "Cambiar"),
                () -> service.extendRepairOrder(9L, 3L, 6),
                () -> service.closeRepairOrder(9L, 3L));
        for (Executable operacion : operaciones) {
            assertEquals("notFound", assertThrows(NotFoundException.class, operacion).getKey());
        }
    }
}
