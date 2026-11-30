package giis.ips.service.ticket;

import giis.ips.config.ClubHours;
import giis.ips.service.audit.AuditLog;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.absence.AbsenceRequestDto;
import giis.ips.domain.model.absence.AbsenceStatus;
import giis.ips.domain.model.absence.AbsenceType;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.domain.model.ticket.NewTicketDto;
import giis.ips.domain.model.ticket.TicketDetailDto;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketFilter;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.domain.model.ticket.event.NewAssignedEventDto;
import giis.ips.domain.model.ticket.event.NewClosedEventDto;
import giis.ips.domain.model.ticket.event.NewCommentedEventDto;
import giis.ips.domain.model.ticket.event.NewCreatedEventDto;
import giis.ips.domain.model.ticket.event.NewInfoAnsweredEventDto;
import giis.ips.domain.model.ticket.event.NewInfoRequestedEventDto;
import giis.ips.domain.model.ticket.event.NewRepairClosedEventDto;
import giis.ips.domain.model.ticket.event.NewRepairExtendedEventDto;
import giis.ips.domain.model.ticket.event.NewRepairOpenedEventDto;
import giis.ips.domain.model.ticket.event.NewReportedEventDto;
import giis.ips.domain.model.ticket.event.NewStatusChangedEventDto;
import giis.ips.domain.model.ticket.event.NewUnassignedEventDto;
import giis.ips.domain.model.ticket.event.TicketEventDto;
import giis.ips.domain.model.ticket.event.TicketEventType;
import giis.ips.domain.model.user.UserDto;
import giis.ips.domain.model.workday.WorkdayDto;
import giis.ips.domain.model.workday.WorkdayType;
import giis.ips.service.absence.AbsenceRequestDao;
import giis.ips.service.booking.BookingService;
import giis.ips.service.course.CourseService;
import giis.ips.service.facility.FacilityDao;
import giis.ips.service.repair.RepairOrderDao;
import giis.ips.service.pool.PoolMeasurementDao;
import giis.ips.service.rental.RentalService;
import giis.ips.service.employee.EmployeeDao;
import giis.ips.service.user.UserDao;
import giis.ips.service.workday.WorkdayDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TicketServiceImplTest {
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);

    @Mock
    private AuditLog auditLog;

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

    private final UserDto empleado = new UserDto(2, "Carlos", "Martínez Ruiz", true);
    private final UserDto marta = new UserDto(3, "Marta", "Sánchez Díaz", true);
    private final FacilityDto piscina = new FacilityDto(5L, "Piscina", POOL, 20, null);

    private static final LocalDateTime LUNES_10H = LocalDateTime.of(2026, 10, 12, 10, 0);

    @BeforeEach
    void setUp(){
        service = servicioA(LUNES_10H);
        lenient().when(facilityDao.exists(piscina.id())).thenReturn(true);
        lenient().when(ticketDao.assignTo(anyLong(), anyLong())).thenReturn(1);
        lenient().when(ticketDao.changeStatus(anyLong(), any())).thenReturn(1);
    }

    private TicketService servicioA(LocalDateTime ahora) {
        Clock clock = Clock.fixed(ahora.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        return new TicketServiceImpl(ticketDao, ticketEventDao, userDao, employeeDao, facilityDao, poolDao, workdayDao, absenceDao,
                repairOrderDao, bookingService, courseService, new ClubHours(LocalTime.of(8, 0), LocalTime.of(22, 0)), rentalService,
                clock, auditLog);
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
        lenient().when(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(9L, 3L)).thenReturn(Optional.of(ticket(3L, status)));
    }

    private static WorkdayDto jornada(UserDto empleado, Set<DayOfWeek> dias) {
        return jornada(empleado, WorkdayType.FULL_TIME, LocalTime.of(8, 0), dias);
    }

    private static WorkdayDto jornada(UserDto empleado, WorkdayType tipo, LocalTime inicio, Set<DayOfWeek> dias) {
        return new WorkdayDto(null, tipo, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                inicio, dias, empleado.id());
    }

    private void trabajanTodosLosDias(UserDto... empleados) {
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleados));
        lenient().when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(Stream.of(empleados)
                .map(e -> jornada(e, EnumSet.allOf(DayOfWeek.class)))
                .toList());
    }

    private void reportadoPor(long employeeId) {
        lenient().when(ticketEventDao.isReporter(3L, employeeId)).thenReturn(true);
    }

    // ---------- Reportar ----------

    @Test
    void reportaTicketQueNoExiste() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);

        long id = service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        assertEquals(1L, id);
        verify(ticketDao).create(TicketType.INCIDENT, 5L);
        verify(ticketEventDao).newCreated(new NewCreatedEventDto(1L, 9L, "Desc", null));
        verify(ticketEventDao, never()).newReported(any());
    }

    @ParameterizedTest
    @EnumSource(TicketType.class)
    void reportarUnaIncidenciaNoCancelaAlquileres(TicketType tipo) throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);

        service.report(9L, new NewTicketDto(tipo, 5L, "Cambiar la red", null));

        verifyNoInteractions(rentalService);
    }

    @Test
    void unaOrdenDeMantenimientoCancelaLosAlquileresDeLaInstalacion() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);

        service.report(9L, new NewTicketDto(TicketType.MAINTENANCE, 5L, "Cambiar la red", null));

        // Los alquileres solo se cancelan al abrir la orden de reparación
        verifyNoInteractions(rentalService);
    }

    @Test
    void unaIncidenciaNoCancelaAlquileres() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verifyNoInteractions(rentalService);
    }

    @Test
    void reportaTicketQueYaExiste() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(true);

        long id = service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", 7L));

        assertEquals(3L, id);
        verify(ticketEventDao).newReported(new NewReportedEventDto(3L, 10L, TicketStatus.ASSIGNED, "Desc", 7L));
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(any());
    }

    @Test
    void reportaTicketNuevoLoAsignaAlEmpleadoConMenosAsignaciones() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado, marta);   // empleado es el primero: menos tickets abiertos

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 2L);
        verify(ticketEventDao).newAssigned(new NewAssignedEventDto(1L, null, TicketStatus.OPEN, null, 2L));
    }

    @Test
    void reportaTicketNuevoSinEmpleadosDisponiblesFalla() {
        permiteCrearTicket();
        trabajanTodosLosDias();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null)));

        assertEquals("ticket.noAvailableEmployee", e.getKey());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(any());
    }

    @Test
    void noSeAsignaAEmpleadosQueNoTrabajanHoyNiManana() throws Exception {
        permiteCrearTicket();
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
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
        when(absenceDao.findApprovedCovering(any())).thenAnswer(inv -> List.of(new AbsenceRequestDto(
                null, AbsenceType.VACATION, inv.getArgument(0), inv.getArgument(0), 1,
                AbsenceStatus.APPROVED, null, null, null, 2L, null)));

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    @Test
    void seAsignaAEmpleadosQueSoloTrabajanManana() throws Exception {
        permiteCrearTicket();
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class)))
                .thenReturn(List.of())                                                       // hoy
                .thenReturn(List.of(jornada(empleado, EnumSet.allOf(DayOfWeek.class))));    // mañana

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 2L);
    }

    @Test
    void noSeAsignaAEmpleadosCuyoTurnoDeHoyYaTermino() throws Exception {
        service = servicioA(LUNES_10H.withHour(20));
        permiteCrearTicket();
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, EnumSet.of(DayOfWeek.MONDAY)),   // lunes de 8 a 16, ya terminó
                jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    @Test
    void noSeAsignaAEmpleadosCuyoTurnoDeMananaEmpiezaDespuesDe24h() throws Exception {
        service = servicioA(LUNES_10H.withHour(6));
        permiteCrearTicket();
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, EnumSet.of(DayOfWeek.TUESDAY)),  // martes a las 8, dentro de 26 h
                jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    @Test
    void laDuracionDelTurnoDependeDelTipoDeJornada() throws Exception {
        service = servicioA(LUNES_10H.withHour(13));
        permiteCrearTicket();
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, WorkdayType.PART_TIME, LocalTime.of(8, 0), EnumSet.of(DayOfWeek.MONDAY)),  // de 8 a 12
                jornada(marta, WorkdayType.FULL_TIME, LocalTime.of(8, 0), EnumSet.of(DayOfWeek.MONDAY))));   // de 8 a 16

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    // ---------- Reasignar al desactivar un empleado ----------

    @Test
    void reasignaCadaIncidenciaAbiertaAlEmpleadoDisponibleYRegistraElEvento() throws Exception {
        when(ticketDao.fetchOpenAssignedTo(20L))
                .thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED), ticket(4L, TicketStatus.PENDING_RESPONSE)));
        trabajanTodosLosDias(empleado);

        service.reassignOpenTicketsOf(20L);

        verify(ticketDao).assignTo(3L, 2L);
        verify(ticketDao).assignTo(4L, 2L);
        verify(ticketEventDao).newAssigned(new NewAssignedEventDto(3L, null, TicketStatus.ASSIGNED, 20L, 2L));
        verify(ticketEventDao).newAssigned(new NewAssignedEventDto(4L, null, TicketStatus.PENDING_RESPONSE, 20L, 2L));
    }

    @Test
    void sinIncidenciasAbiertasNoReasignaNada() throws Exception {
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of());

        service.reassignOpenTicketsOf(20L);

        verify(employeeDao, never()).getWorkingOnFacilityOrderedByOpenedTickets(anyLong());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(any());
    }

    @Test
    void alReasignarSeBuscaUnCandidatoPorCadaIncidenciaParaRepartirLaCarga() throws Exception {
        when(ticketDao.fetchOpenAssignedTo(20L))
                .thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED), ticket(4L, TicketStatus.ASSIGNED)));
        trabajanTodosLosDias(empleado);

        service.reassignOpenTicketsOf(20L);

        verify(employeeDao, times(2)).getWorkingOnFacilityOrderedByOpenedTickets(5L);
    }

    @Test
    void siNadieEstaDisponibleNoSeReasignaYSeInformaDelError() {
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of());

        ValidationException e = assertThrows(ValidationException.class, () -> service.reassignOpenTicketsOf(20L));

        assertEquals("ticket.noAvailableEmployee", e.getKey());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(any());
    }

    @Test
    void alReasignarSeAdmiteAQuienEmpiezaATrabajarDentroDeLas72Horas() throws Exception {
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, EnumSet.of(DayOfWeek.THURSDAY)),  // jueves a las 8, dentro de 70 h
                jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        service.reassignOpenTicketsOf(20L);

        verify(ticketDao).assignTo(3L, 2L);
    }

    @Test
    void alAsignarUnTicketNuevoLaVentanaSigueSiendoDe24Horas() throws Exception {
        permiteCrearTicket();
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, EnumSet.of(DayOfWeek.THURSDAY)),  // jueves a las 8, fuera de las 24 h
                jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketDao).assignTo(1L, 3L);
    }

    @Test
    void alReasignarNoSeAdmiteAQuienEmpiezaDespuesDeLas72Horas() throws Exception {
        service = servicioA(LUNES_10H.withHour(6));
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED)));
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(empleado, marta));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of(
                jornada(empleado, EnumSet.of(DayOfWeek.THURSDAY)),  // jueves a las 8, a 74 h: fuera de la ventana
                jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        service.reassignOpenTicketsOf(20L);

        verify(ticketDao).assignTo(3L, 3L);
    }

    @Test
    void alReasignarTampocoSeAdmiteAEmpleadosConAusenciaAprobada() throws Exception {
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED)));
        trabajanTodosLosDias(empleado, marta);
        when(absenceDao.findApprovedCovering(any())).thenAnswer(inv -> List.of(new AbsenceRequestDto(
                null, AbsenceType.VACATION, inv.getArgument(0), inv.getArgument(0), 1,
                AbsenceStatus.APPROVED, null, null, null, 2L, null)));

        service.reassignOpenTicketsOf(20L);

        verify(ticketDao).assignTo(3L, 3L);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void siAlReasignarNoSeModificaExactamenteUnaFilaFallaConIllegalState(int filas) {
        when(ticketDao.fetchOpenAssignedTo(20L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED)));
        trabajanTodosLosDias(empleado);
        when(ticketDao.assignTo(3L, 2L)).thenReturn(filas);

        assertThrows(IllegalStateException.class, () -> service.reassignOpenTicketsOf(20L));

        verify(ticketEventDao, never()).newAssigned(any());
    }

    @Test
    void reportaTicketQueYaExisteNoLoReasigna() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));

        service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(employeeDao, never()).getWorkingOnFacilityOrderedByOpenedTickets(anyLong());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(any());
    }

    @Test
    void reportaTicketQueYaExisteSinAsignarLoAsigna() throws Exception {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.OPEN)));
        trabajanTodosLosDias(empleado);

        service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(ticketEventDao).newReported(new NewReportedEventDto(3L, 10L, TicketStatus.OPEN, "Desc", null));
        verify(ticketDao).assignTo(3L, 2L);
        verify(ticketEventDao).newAssigned(new NewAssignedEventDto(3L, null, TicketStatus.OPEN, null, 2L));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void siAlAsignarNoSeModificaExactamenteUnaFilaFallaConIllegalState(int filas) {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);
        when(ticketDao.assignTo(1L, 2L)).thenReturn(filas);

        assertThrows(IllegalStateException.class, () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null)));

        verify(ticketEventDao, never()).newAssigned(any());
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
        verify(ticketEventDao, never()).newCreated(any());
        verify(ticketEventDao, never()).newReported(any());
    }

    @Test
    void noSeReportaSinTipo() {
        permiteCrearTicket();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(null, 5L, "Desc", null)));

        assertEquals("ticket.typeRequired", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(any());
    }

    @Test
    void noSeReportaEnInstalacionQueNoExiste() {
        permiteCrearTicket();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.INCIDENT, 99L, "Desc", null)));

        assertEquals("ticket.facilityNotFound", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(any());
        verify(ticketEventDao, never()).newReported(any());
    }

    @Test
    void reportaTicketConMedicionDeLaInstalacion() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(true);

        long id = service.report(9L, new NewTicketDto(TicketType.WATER_QUALITY, 5L, "Desc", 7L));

        assertEquals(1L, id);
        verify(ticketEventDao).newCreated(new NewCreatedEventDto(1L, 9L, "Desc", 7L));
    }

    @Test
    void noSeReportaConMedicionQueNoEsDeLaInstalacion() {
        permiteCrearTicket();
        when(poolDao.belongsToFacility(7L, 5L)).thenReturn(false);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(9L, new NewTicketDto(TicketType.WATER_QUALITY, 5L, "Desc", 7L)));

        assertEquals("ticket.poolMeasurementNotFound", e.getKey());
        verify(ticketDao, never()).create(any(), anyLong());
        verify(ticketEventDao, never()).newCreated(any());
        verify(ticketEventDao, never()).newReported(any());
    }

    @Test
    void sinMedicionNoSeConsultaLaMedicion() throws Exception {
        permiteCrearTicket();
        trabajanTodosLosDias(empleado);

        service.report(9L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null));

        verify(poolDao, never()).belongsToFacility(anyLong(), anyLong());
    }

    // ---------- Listar ----------

    @Test
    void adminVeTodosLosTickets() {
        List<TicketDto> todos = List.of(ticket(1L, TicketStatus.OPEN), ticket(3L, TicketStatus.ASSIGNED));
        when(userDao.isAdmin(1L)).thenReturn(true);
        when(ticketDao.fetchAllTickets()).thenReturn(todos);

        assertEquals(todos, service.getTicketsVisibleTo(1L));
        verify(ticketDao, never()).fetchTicketsCreatedReportedOrAssignedTo(anyLong());
    }

    @Test
    void empleadoSoloVeSusTickets() {
        List<TicketDto> suyos = List.of(ticket(3L, TicketStatus.ASSIGNED));
        when(userDao.isAdmin(9L)).thenReturn(false);
        when(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(9L)).thenReturn(suyos);

        assertEquals(suyos, service.getTicketsVisibleTo(9L));
        verify(ticketDao, never()).fetchAllTickets();
    }

    // ---------- Listar paginado ----------

    private static List<TicketDto> tickets(long... ids) {
        return Arrays.stream(ids).mapToObj(id -> ticket(id, TicketStatus.ASSIGNED)).toList();
    }

    private static List<Long> ids(Page<TicketDto> page) {
        return page.getContent().stream().map(TicketDto::id).toList();
    }

    @Test
    void adminPaginaTodosLosTicketsRespetandoElOrdenDelDao() {
        when(userDao.isAdmin(1L)).thenReturn(true);
        when(ticketDao.fetchAllTickets()).thenReturn(tickets(9, 8, 7, 6, 5));

        Page<TicketDto> segunda = service.getTicketsPageVisibleTo(1L, TicketFilter.none(), PageRequest.of(1, 2));

        assertEquals(List.of(7L, 6L), ids(segunda));
        assertEquals(5L, segunda.getTotalElements());
        assertEquals(3, segunda.getTotalPages());
        assertTrue(segunda.hasPrevious());
        assertTrue(segunda.hasNext());
        verify(ticketDao, never()).fetchTicketsCreatedReportedOrAssignedTo(anyLong());
    }

    @Test
    void empleadoPaginaSoloSusTicketsYLaUltimaPaginaPuedeEstarIncompleta() {
        when(userDao.isAdmin(9L)).thenReturn(false);
        when(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(9L)).thenReturn(tickets(7, 5, 2, 1));

        Page<TicketDto> primera = service.getTicketsPageVisibleTo(9L, TicketFilter.none(), PageRequest.of(0, 3));
        Page<TicketDto> segunda = service.getTicketsPageVisibleTo(9L, TicketFilter.none(), PageRequest.of(1, 3));

        assertEquals(List.of(7L, 5L, 2L), ids(primera));
        assertEquals(List.of(1L), ids(segunda));
        assertEquals(2, primera.getTotalPages());
        assertFalse(segunda.hasNext());
        verify(ticketDao, never()).fetchAllTickets();
    }

    @Test
    void empleadoConPaginaFueraDeRangoRecibePaginaVaciaSinExcepcion() {
        when(userDao.isAdmin(9L)).thenReturn(false);
        when(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(9L)).thenReturn(List.of(ticket(3L, TicketStatus.ASSIGNED)));

        Page<TicketDto> page = service.getTicketsPageVisibleTo(9L, TicketFilter.none(), PageRequest.of(5, 10));

        assertTrue(page.getContent().isEmpty());
        assertEquals(1L, page.getTotalElements());
    }

    // ---------- Listar filtrado ----------

    private static TicketDto ticket(long id, TicketType type, LocalDate openedOn, Long assigneeId) {
        return new TicketDto(id, type, TicketStatus.ASSIGNED, openedOn, null, 5L, assigneeId);
    }

    private static final LocalDate DIA_1 = LocalDate.of(2026, 10, 1);
    private static final LocalDate DIA_2 = LocalDate.of(2026, 10, 2);
    private static final LocalDate DIA_3 = LocalDate.of(2026, 10, 3);

    private void adminVe(TicketDto... tickets) {
        when(userDao.isAdmin(1L)).thenReturn(true);
        when(ticketDao.fetchAllTickets()).thenReturn(List.of(tickets));
    }

    private List<Long> filtrar(TicketFilter filter) {
        return ids(service.getTicketsPageVisibleTo(1L, filter, PageRequest.of(0, 10)));
    }

    @Test
    void filtroPorRangoDeFechasIncluyeAmbosExtremos() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 2L), ticket(2, TicketType.INCIDENT, DIA_2, 2L),
                ticket(3, TicketType.INCIDENT, DIA_3, 2L));

        assertEquals(List.of(2L, 3L), filtrar(new TicketFilter(DIA_2, DIA_3, null, null, null)));
        assertEquals(List.of(1L, 2L), filtrar(new TicketFilter(null, DIA_2, null, null, null)));
    }

    @Test
    void filtroPorTipo() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 2L), ticket(2, TicketType.MAINTENANCE, DIA_1, 2L));

        assertEquals(List.of(2L), filtrar(new TicketFilter(null, null, TicketType.MAINTENANCE, null, null)));
    }

    @Test
    void filtroPorAsignadoExcluyeLosSinAsignar() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 2L), ticket(2, TicketType.INCIDENT, DIA_1, 3L),
                ticket(3, TicketType.INCIDENT, DIA_1, null));

        assertEquals(List.of(2L), filtrar(new TicketFilter(null, null, null, 3L, null)));
    }

    @Test
    void filtroPorReportanteUsaLosTicketsQueHaCreadoOReportado() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 2L), ticket(2, TicketType.INCIDENT, DIA_1, 2L),
                ticket(3, TicketType.INCIDENT, DIA_1, 2L));
        when(ticketEventDao.fetchTicketIdsReportedBy(4L)).thenReturn(Set.of(1L, 3L));

        assertEquals(List.of(1L, 3L), filtrar(new TicketFilter(null, null, null, null, 4L)));
    }

    @Test
    void sinFiltroPorReportanteNoConsultaLosEventos() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 2L));

        assertEquals(List.of(1L), filtrar(TicketFilter.none()));
        verify(ticketEventDao, never()).fetchTicketIdsReportedBy(anyLong());
    }

    @Test
    void variosFiltrosSeCombinan() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 3L), ticket(2, TicketType.MAINTENANCE, DIA_2, 3L),
                ticket(3, TicketType.MAINTENANCE, DIA_2, 2L), ticket(4, TicketType.MAINTENANCE, DIA_3, 3L));

        assertEquals(List.of(2L), filtrar(new TicketFilter(DIA_2, DIA_2, TicketType.MAINTENANCE, 3L, null)));
    }

    @Test
    void elTotalDePaginasCuentaSoloLosFiltrados() {
        adminVe(ticket(1, TicketType.INCIDENT, DIA_1, 2L), ticket(2, TicketType.MAINTENANCE, DIA_1, 2L),
                ticket(3, TicketType.MAINTENANCE, DIA_1, 2L), ticket(4, TicketType.INCIDENT, DIA_1, 2L));

        Page<TicketDto> page = service.getTicketsPageVisibleTo(1L,
                new TicketFilter(null, null, TicketType.MAINTENANCE, null, null), PageRequest.of(0, 1));

        assertEquals(List.of(2L), ids(page));
        assertEquals(2L, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
    }

    @Test
    void elFiltroNoAmpliaLaVisibilidadDeUnEmpleado() {
        when(userDao.isAdmin(9L)).thenReturn(false);
        when(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(9L))
                .thenReturn(List.of(ticket(1, TicketType.INCIDENT, DIA_1, 3L)));

        Page<TicketDto> page = service.getTicketsPageVisibleTo(9L,
                new TicketFilter(null, null, null, 3L, null), PageRequest.of(0, 10));

        assertEquals(List.of(1L), ids(page));
        verify(ticketDao, never()).fetchAllTickets();
    }

    // ---------- Gestión del administrador: reasignar ----------

    private void esAdmin(long id) {
        lenient().when(userDao.isAdmin(id)).thenReturn(true);
    }

    private void existeTicket(TicketStatus status, Long assigneeId) {
        lenient().when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(
                new TicketDto(3L, TicketType.INCIDENT, status, LocalDate.of(2026, 10, 12), null, 5L, assigneeId)));
    }

    private void empleadoAsignable(long id) {
        UserDto asignable = new UserDto(id, "Ana", "Pérez", true);
        lenient().when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(asignable));
        lenient().when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class)))
                .thenReturn(List.of(jornada(asignable, EnumSet.allOf(DayOfWeek.class))));
    }

    @Test
    void adminReasignaYRegistraElEventoConElAnteriorAsignado() throws Exception {
        esAdmin(1L);
        existeTicket(TicketStatus.PENDING_RESPONSE, 20L);
        empleadoAsignable(7L);

        service.adminReassign(1L, 3L, 7L);

        verify(ticketDao).assignTo(3L, 7L);
        verify(ticketEventDao).newAssigned(new NewAssignedEventDto(3L, 1L, TicketStatus.PENDING_RESPONSE, 20L, 7L));
    }

    @Test
    void adminReasignaUnTicketSinAsignar() throws Exception {
        esAdmin(1L);
        existeTicket(TicketStatus.OPEN, null);
        empleadoAsignable(7L);

        service.adminReassign(1L, 3L, 7L);

        verify(ticketEventDao).newAssigned(new NewAssignedEventDto(3L, 1L, TicketStatus.OPEN, null, 7L));
    }

    @Test
    void adminDejaSinAsignarYRegistraElEventoSinNuevoAsignado() throws Exception {
        esAdmin(1L);
        existeTicket(TicketStatus.PENDING_RESPONSE, 20L);
        when(ticketDao.unAssign(3L)).thenReturn(1);

        service.adminReassign(1L, 3L, null);

        verify(ticketDao).unAssign(3L);
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao).newUnassigned(new NewUnassignedEventDto(3L, 1L, TicketStatus.PENDING_RESPONSE, 20L));
        verify(ticketEventDao, never()).newAssigned(any());
        verify(employeeDao, never()).getWorkingOnFacilityOrderedByOpenedTickets(anyLong());
    }

    @Test
    void adminReasignaAUnEmpleadoNoDesasigna() throws Exception {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        empleadoAsignable(7L);

        service.adminReassign(1L, 3L, 7L);

        verify(ticketDao, never()).unAssign(anyLong());
        verify(ticketEventDao, never()).newUnassigned(any());
    }

    @Test
    void dejarSinAsignarUnTicketYaSinAsignarFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.OPEN, null);

        ValidationException e = assertThrows(ValidationException.class, () -> service.adminReassign(1L, 3L, null));
        assertEquals("ticket.sameAssignee", e.getKey());
        verify(ticketDao, never()).unAssign(anyLong());
    }

    @Test
    void reasignarSinSerAdminEsForbidden() {
        when(userDao.isAdmin(9L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.adminReassign(9L, 3L, 7L));
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
    }

    @Test
    void reasignarTicketInexistenteEsNotFound() {
        esAdmin(1L);
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.adminReassign(1L, 3L, 7L));
    }

    @Test
    void reasignarTicketCerradoFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.CLOSED, 20L);
        empleadoAsignable(7L);

        ValidationException e = assertThrows(ValidationException.class, () -> service.adminReassign(1L, 3L, 7L));
        assertEquals("ticket.alreadyClosed", e.getKey());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
    }

    @Test
    void reasignarAlMismoEmpleadoFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 7L);
        empleadoAsignable(7L);

        ValidationException e = assertThrows(ValidationException.class, () -> service.adminReassign(1L, 3L, 7L));
        assertEquals("ticket.sameAssignee", e.getKey());
    }

    private void reasignarA7FallaPorNoCumplirRequisitos() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.adminReassign(1L, 3L, 7L));
        assertEquals("ticket.assigneeNotEligible", e.getKey());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verify(ticketEventDao, never()).newAssigned(any());
    }

    @Test
    void reasignarAEmpleadoDeOtroEquipoFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        trabajanTodosLosDias(empleado);

        reasignarA7FallaPorNoCumplirRequisitos();
    }

    @Test
    void reasignarAEmpleadoSinTurnoEnLaVentanaFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L))
                .thenReturn(List.of(new UserDto(7L, "Ana", "Pérez", true)));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class))).thenReturn(List.of());

        reasignarA7FallaPorNoCumplirRequisitos();
    }

    @Test
    void reasignarAEmpleadoConPermisoEnLaVentanaFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        empleadoAsignable(7L);
        when(absenceDao.findApprovedCovering(any())).thenAnswer(inv -> List.of(new AbsenceRequestDto(
                null, AbsenceType.VACATION, inv.getArgument(0), inv.getArgument(0), 1,
                AbsenceStatus.APPROVED, null, null, null, 7L, null)));

        reasignarA7FallaPorNoCumplirRequisitos();
    }

    // ---------- Gestión del administrador: cambiar estado ----------

    @ParameterizedTest
    @EnumSource(TicketStatus.class)
    void cambiarEstadoDeUnTicketCerradoFalla(TicketStatus destino) {
        esAdmin(1L);
        existeTicket(TicketStatus.CLOSED, 20L);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.adminChangeStatus(1L, 3L, destino));
        assertEquals("ticket.alreadyClosed", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verify(ticketEventDao, never()).newStatusChanged(any());
    }

    @Test
    void adminCambiaEntreEstadosAbiertosYRegistraElEvento() throws Exception {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        service.adminChangeStatus(1L, 3L, TicketStatus.PENDING_RESPONSE);

        verify(ticketEventDao).newStatusChanged(
                new NewStatusChangedEventDto(3L, 1L, TicketStatus.ASSIGNED, TicketStatus.PENDING_RESPONSE));
    }

    @Test
    void adminCerrarRegistraUnEventoDeCierre() throws Exception {
        esAdmin(1L);
        existeTicket(TicketStatus.OPEN, null);

        service.adminChangeStatus(1L, 3L, TicketStatus.CLOSED);

        verify(ticketDao).changeStatus(3L, TicketStatus.CLOSED);
        verify(ticketEventDao).newClosed(new NewClosedEventDto(3L, 1L, TicketStatus.OPEN));
        verify(ticketEventDao, never()).newStatusChanged(any());
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"CLOSED", "PENDING_RESPONSE"})
    void adminCambiarEstadoConUnaOrdenProgramadaFalla(TicketStatus nuevo) {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        ordenProgramada();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.adminChangeStatus(1L, 3L, nuevo));

        assertEquals("ticket.inRepair", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verify(repairOrderDao, never()).close(anyLong(), anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void adminReasignarConUnaOrdenProgramadaFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        ordenProgramada();

        ValidationException e = assertThrows(ValidationException.class, () -> service.adminReassign(1L, 3L, 7L));

        assertEquals("ticket.inRepair", e.getKey());
        verify(ticketDao, never()).assignTo(anyLong(), anyLong());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void cambiarAlMismoEstadoFalla() {
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.adminChangeStatus(1L, 3L, TicketStatus.ASSIGNED));
        assertEquals("ticket.sameStatus", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @Test
    void cambiarEstadoSinSerAdminEsForbidden() {
        when(userDao.isAdmin(9L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.adminChangeStatus(9L, 3L, TicketStatus.CLOSED));
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    // ---------- Usuarios del historial ----------

    @Test
    void detalleDevuelveAutoresYAsignadosSinRepetir() throws Exception {
        UserDto marta = new UserDto(3, "Marta", "Sánchez Díaz", true);
        UserDto laura = new UserDto(1, "Laura", "García López", true);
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
                3L, actorId, previousAssigneeId, newAssigneeId, null, null, null, null);
    }

    // ---------- Comentar ----------

    @Test
    void comentaUnPendingResponse() throws Exception {
        ticketVisible(TicketStatus.PENDING_RESPONSE);
        reportadoPor(9L);

        service.comment(9L, 3L, "Desc");

        InOrder orden = inOrder(ticketEventDao);
        orden.verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 9L, TicketStatus.PENDING_RESPONSE, TicketStatus.PENDING_RESPONSE, "Desc"));
        orden.verify(ticketEventDao).newInfoAnswered(new NewInfoAnsweredEventDto(3L, null, TicketStatus.PENDING_RESPONSE));
        verify(ticketDao).changeStatus(3L, TicketStatus.ASSIGNED);
    }

    @Test
    void comentaUnPendingResponseQueReportoDespuesLoDevuelveAAsignado() throws Exception {
        ticketVisible(TicketStatus.PENDING_RESPONSE);
        reportadoPor(10L);
        reportadoPor(9L);   // el 9 no la creó, la volvió a reportar

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newInfoAnswered(new NewInfoAnsweredEventDto(3L, null, TicketStatus.PENDING_RESPONSE));
        verify(ticketDao).changeStatus(3L, TicketStatus.ASSIGNED);
    }

    @Test
    void comentaUnPendingResponseQueNoEsSuyoNoCambiaElEstado() throws Exception {
        ticketVisible(TicketStatus.PENDING_RESPONSE);
        reportadoPor(10L);   // lo reportó otro, comenta el 9

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 9L, TicketStatus.PENDING_RESPONSE, TicketStatus.PENDING_RESPONSE, "Desc"));
        verify(ticketEventDao, never()).newInfoAnswered(any());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"PENDING_RESPONSE", "CLOSED"}, mode = EnumSource.Mode.EXCLUDE)
    void comentaUnNoPendingResponseNoCambiaElEstado(TicketStatus estado) throws Exception {
        ticketVisible(estado);
        reportadoPor(9L);

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 9L, estado, estado, "Desc"));
        verify(ticketEventDao, never()).newInfoAnswered(any());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @Test
    void comentaTicketPropioAunqueEsteAsignadoAOtro() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);   // asignado al 20, comenta el 9
        reportadoPor(9L);

        service.comment(9L, 3L, "Desc");

        verify(ticketEventDao).newCommented(argThat(e -> e.ticketId() == 3L && e.actorId() == 9L && "Desc".equals(e.comment())));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void noSeGuardaUnComentarioVacio(String comentario) {
        ticketVisible(TicketStatus.PENDING_RESPONSE);

        ValidationException e = assertThrows(ValidationException.class, () -> service.comment(9L, 3L, comentario));

        assertEquals("ticket.commentRequired", e.getKey());
        verify(ticketEventDao, never()).newCommented(any());
    }

    @Test
    void comentarTicketCerradoFalla() {
        ticketVisible(TicketStatus.CLOSED);
        reportadoPor(9L);

        ValidationException e = assertThrows(ValidationException.class, () -> service.comment(9L, 3L, "Hola"));

        assertEquals("ticket.alreadyClosed", e.getKey());
        verify(ticketEventDao, never()).newCommented(any());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @Test
    void comentaTicketNoVisibleOQueNoExiste() {
        when(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(9L, 3L)).thenReturn(Optional.empty());

        NotFoundException e = assertThrows(NotFoundException.class, () -> service.comment(9L, 3L, "Hola"));

        assertEquals("notFound", e.getKey());
        verify(ticketEventDao, never()).newCommented(any());
    }

    // ---------- Consultar eventos ----------

    @Test
    void fetchEventosDeTicketVisible() throws Exception {
        TicketDto visible = ticket(3L, TicketStatus.OPEN);
        List<TicketEventDto> eventos = List.of(new TicketEventDto(1L, TicketEventType.CREATED, null, TicketStatus.OPEN,
                "Desc", LocalDateTime.of(2026, 10, 12, 9, 0), 3L, 9L, null, null, null, null, null, null));
        when(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(9L, 3L)).thenReturn(Optional.of(visible));
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(eventos);

        TicketDetailDto detalle = service.getEventsFromTicket(9L, 3L);

        assertEquals(visible, detalle.ticket());
        assertEquals(eventos, detalle.events());
    }

    @Test
    void detalleIncluyeElNombreDeLaInstalacion() throws Exception {
        ticketVisible(TicketStatus.OPEN);
        when(facilityDao.getById(5L)).thenReturn(Optional.of(piscina));

        assertEquals("Piscina", service.getEventsFromTicket(9L, 3L).facilityName());
    }

    @Test
    void detalleParaUnAdminSoloIncluyeLosEmpleadosQueCumplenLosRequisitos() throws Exception {
        UserDto sinTurno = new UserDto(8L, "Luis", "Gómez", true);
        esAdmin(1L);
        existeTicket(TicketStatus.OPEN, null);
        when(employeeDao.getWorkingOnFacilityOrderedByOpenedTickets(5L)).thenReturn(List.of(marta, sinTurno));
        when(workdayDao.getActiveOn(anyCollection(), any(LocalDate.class)))
                .thenReturn(List.of(jornada(marta, EnumSet.allOf(DayOfWeek.class))));

        assertEquals(List.of(marta), service.getEventsFromTicket(1L, 3L).assignableEmployees());
    }

    @Test
    void detalleParaUnAdminMantieneAlAsignadoActualAunqueNoCumplaLosRequisitos() throws Exception {
        UserDto asignado = new UserDto(20L, "Luis", "Gómez", true);
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 20L);
        trabajanTodosLosDias(marta);
        when(userDao.getById(20L)).thenReturn(Optional.of(asignado));

        assertEquals(List.of(marta, asignado), service.getEventsFromTicket(1L, 3L).assignableEmployees());
    }

    @Test
    void detalleParaUnEmpleadoNoIncluyeEmpleadosAsignables() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);

        assertTrue(service.getEventsFromTicket(9L, 3L).assignableEmployees().isEmpty());
        verify(employeeDao, never()).getWorkingOnFacilityOrderedByOpenedTickets(anyLong());
    }

    @Test
    void fetchEventosTicketNoVisibleOQueNoExiste() {
        when(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(9L, 3L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getEventsFromTicket(9L, 3L));
        verify(ticketEventDao, never()).getLinkedTo(anyLong());
    }

    @Test
    void adminVeEventosDeCualquierTicket() throws Exception {
        TicketDto ajeno = ticket(3L, TicketStatus.ASSIGNED);
        when(userDao.isAdmin(1L)).thenReturn(true);
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(ajeno));

        assertEquals(ajeno, service.getEventsFromTicket(1L, 3L).ticket());
        verify(ticketDao, never()).fetchTicketIfCreatedReportedOrAssignedTo(anyLong(), anyLong());
    }

    @Test
    void adminTicketQueNoExisteDaNotFound() {
        when(userDao.isAdmin(1L)).thenReturn(true);
        when(ticketDao.fetchTicket(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getEventsFromTicket(1L, 999L));
    }

    @Test
    void adminComentaTicketAjeno() throws Exception {
        when(userDao.isAdmin(1L)).thenReturn(true);
        when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        reportadoPor(9L);

        service.comment(1L, 3L, "Desc");

        verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 1L, TicketStatus.ASSIGNED, TicketStatus.ASSIGNED, "Desc"));
    }

    // ---------- Cerrar ----------

    private void asignadoA(long employeeId, TicketStatus status) {
        lenient().when(ticketDao.isAssignedTo(3L, employeeId)).thenReturn(true);
        lenient().when(ticketDao.fetchTicket(3L)).thenReturn(Optional.of(
                new TicketDto(3L, TicketType.INCIDENT, status, LocalDate.of(2026, 10, 12), null, 5L, employeeId)));
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = "CLOSED", mode = EnumSource.Mode.EXCLUDE)
    void cerrarComentaYLuegoCierra(TicketStatus estado) throws Exception {
        asignadoA(9L, estado);

        service.close(9L, 3L, "Arreglado");

        InOrder orden = inOrder(ticketEventDao);
        orden.verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 9L, estado, estado, "Arreglado"));
        orden.verify(ticketEventDao).newClosed(new NewClosedEventDto(3L, 9L, estado));
        verify(ticketDao).changeStatus(3L, TicketStatus.CLOSED);
    }

    @Test
    void cerrarNoAsignadoDaForbidden() {
        when(ticketDao.isAssignedTo(3L, 9L)).thenReturn(false);

        ForbiddenException e = assertThrows(ForbiddenException.class, () -> service.close(9L, 3L, "Arreglado"));

        assertEquals("forbidden", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void cerrarTicketYaCerradoFalla() {
        asignadoA(9L, TicketStatus.CLOSED);

        ValidationException e = assertThrows(ValidationException.class, () -> service.close(9L, 3L, "Otra vez"));

        assertEquals("ticket.alreadyClosed", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void cerrarSinComentarioFalla(String comentario) {
        asignadoA(9L, TicketStatus.ASSIGNED);

        ValidationException e = assertThrows(ValidationException.class, () -> service.close(9L, 3L, comentario));

        assertEquals("ticket.commentRequired", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void cerrarSinModificarFilasDaNotFound() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        when(ticketDao.changeStatus(3L, TicketStatus.CLOSED)).thenReturn(0);

        NotFoundException e = assertThrows(NotFoundException.class, () -> service.close(9L, 3L, "Arreglado"));

        assertEquals("notFound", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void cerrarConUnaOrdenProgramadaFallaYNoCierraLaOrden() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenProgramada();

        ValidationException e = assertThrows(ValidationException.class, () -> service.close(9L, 3L, "Arreglado"));

        assertEquals("ticket.inRepair", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verify(repairOrderDao, never()).close(anyLong(), anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void solicitarInfoConUnaOrdenProgramadaFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenProgramada();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.requestInfo(9L, 3L, "¿Qué vestuario?"));

        assertEquals("ticket.inRepair", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void cerrarSinOrdenDeReparacionNoCierraNinguna() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);

        service.close(9L, 3L, "Arreglado");

        verify(repairOrderDao, never()).close(anyLong(), anyLong(), any());
    }

    @Test
    void cerrarConLaIncidenciaEnReparacionFallaYNoCierraLaOrden() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        incidenciaEnReparacion();

        ValidationException e = assertThrows(ValidationException.class, () -> service.close(9L, 3L, "Arreglado"));

        assertEquals("ticket.inRepair", e.getKey());
        verify(repairOrderDao, never()).close(anyLong(), anyLong(), any());
    }

    // ---------- Solicitar información ----------

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"CLOSED", "PENDING_RESPONSE"}, mode = EnumSource.Mode.EXCLUDE)
    void solicitarInfoComentaYLuegoPasaAPendingResponse(TicketStatus estado) throws Exception {
        asignadoA(9L, estado);

        service.requestInfo(9L, 3L, "¿Qué vestuario?");

        InOrder orden = inOrder(ticketEventDao);
        orden.verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 9L, estado, estado, "¿Qué vestuario?"));
        orden.verify(ticketEventDao).newInfoRequested(new NewInfoRequestedEventDto(3L, 9L, estado));
        verify(ticketDao).changeStatus(3L, TicketStatus.PENDING_RESPONSE);
    }

    @Test
    void solicitarInfoDeTicketYaPendienteSoloComenta() throws Exception {
        asignadoA(9L, TicketStatus.PENDING_RESPONSE);

        service.requestInfo(9L, 3L, "¿Y el otro vestuario?");

        verify(ticketEventDao).newCommented(new NewCommentedEventDto(3L, 9L, TicketStatus.PENDING_RESPONSE, TicketStatus.PENDING_RESPONSE, "¿Y el otro vestuario?"));
        verify(ticketEventDao, never()).newInfoRequested(any());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @Test
    void solicitarInfoNoAsignadoDaForbidden() {
        when(ticketDao.isAssignedTo(3L, 9L)).thenReturn(false);

        ForbiddenException e = assertThrows(ForbiddenException.class, () -> service.requestInfo(9L, 3L, "¿Qué vestuario?"));

        assertEquals("forbidden", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void solicitarInfoDeTicketCerradoFalla() {
        asignadoA(9L, TicketStatus.CLOSED);

        ValidationException e = assertThrows(ValidationException.class, () -> service.requestInfo(9L, 3L, "¿Qué vestuario?"));

        assertEquals("ticket.alreadyClosed", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void solicitarInfoSinComentarioFalla(String comentario) {
        asignadoA(9L, TicketStatus.ASSIGNED);

        ValidationException e = assertThrows(ValidationException.class, () -> service.requestInfo(9L, 3L, comentario));

        assertEquals("ticket.commentRequired", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void solicitarInfoSinModificarFilasDaNotFound() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        when(ticketDao.changeStatus(3L, TicketStatus.PENDING_RESPONSE)).thenReturn(0);

        NotFoundException e = assertThrows(NotFoundException.class, () -> service.requestInfo(9L, 3L, "¿Qué vestuario?"));

        assertEquals("notFound", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    private static final LocalDateTime FIN_ORDEN = LUNES_10H.plusHours(4);

    private static RepairOrderDto orden(long id, int horas, LocalDateTime inicio, LocalDateTime fin) {
        return new RepairOrderDto(id, 3L, 5L, 9L, "Cambiar el cristal", horas, inicio, inicio, fin, null, null);
    }

    private void ordenEnCurso() {
        lenient().when(repairOrderDao.findUnfinishedByTicket(3L, LUNES_10H))
                .thenReturn(Optional.of(orden(7L, 4, LUNES_10H, FIN_ORDEN)));
    }

    private void ordenProgramada() {
        lenient().when(repairOrderDao.findUnfinishedByTicket(3L, LUNES_10H))
                .thenReturn(Optional.of(orden(7L, 4, LUNES_10H.plusDays(1), FIN_ORDEN.plusDays(1))));
    }

    private void incidenciaEnReparacion() {
        ordenEnCurso();
    }

    @Test
    void abrirOrdenBloqueaLaInstalacionYCancelaReservasYSesionesDeCursos() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        when(repairOrderDao.insert(3L, 5L, 9L, "Cambiar el cristal", 4, LUNES_10H, LUNES_10H, FIN_ORDEN)).thenReturn(7L);
        when(bookingService.cancelBookingsForRepair(5L, LUNES_10H, FIN_ORDEN)).thenReturn(2);
        when(courseService.countSessionsAffectedByRepair(5L, LUNES_10H, FIN_ORDEN)).thenReturn(1);
        when(rentalService.cancelForRepair(5L, 3L, LUNES_10H, FIN_ORDEN)).thenReturn(1);

        int canceladas = service.openRepairOrder(9L, 3L, LUNES_10H, 4, "Cambiar el cristal");

        assertEquals(4, canceladas);
        InOrder orden = inOrder(repairOrderDao, bookingService, courseService, rentalService);
        orden.verify(repairOrderDao).lockFacility(5L);
        orden.verify(repairOrderDao).insert(3L, 5L, 9L, "Cambiar el cristal", 4, LUNES_10H, LUNES_10H, FIN_ORDEN);
        orden.verify(bookingService).cancelBookingsForRepair(5L, LUNES_10H, FIN_ORDEN);
        orden.verify(courseService).countSessionsAffectedByRepair(5L, LUNES_10H, FIN_ORDEN);
        orden.verify(rentalService).cancelForRepair(5L, 3L, LUNES_10H, FIN_ORDEN);
        verify(ticketDao, never()).changeStatus(anyLong(), any());
        verify(ticketEventDao).newRepairOpened(new NewRepairOpenedEventDto(3L, 9L, TicketStatus.ASSIGNED,
                "Cambiar el cristal", LUNES_10H, FIN_ORDEN, 4));
    }

    @Test
    void previsualizarAbrirOrdenCuentaReservasYSesionesSinCrearNada() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        when(bookingService.countBookingsForRepair(5L, LUNES_10H, FIN_ORDEN)).thenReturn(2);
        when(courseService.countSessionsAffectedByRepair(5L, LUNES_10H, FIN_ORDEN)).thenReturn(1);
        when(rentalService.countForRepair(5L, LUNES_10H, FIN_ORDEN)).thenReturn(1);

        int afectadas = service.previewOpenRepairOrder(9L, 3L, LUNES_10H, 4, "Cambiar el cristal");

        assertEquals(4, afectadas);
        verify(repairOrderDao, never()).insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any());
        verify(bookingService, never()).cancelBookingsForRepair(anyLong(), any(), any());
        verify(rentalService, never()).cancelForRepair(anyLong(), anyLong(), any(), any());
    }

    @Test
    void previsualizarAbrirOrdenValidaIgualQueAbrirla() {
        asignadoA(9L, TicketStatus.ASSIGNED);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.previewOpenRepairOrder(9L, 3L, LUNES_10H, 4, " "));

        assertEquals("repair.actionsRequired", e.getKey());
        verifyNoInteractions(bookingService, courseService);
    }

    @Test
    void abrirOrdenCuentaSoloElHorarioDelClub() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 12, 20, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 10, 13, 10, 0);
        when(repairOrderDao.insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any())).thenReturn(7L);

        service.openRepairOrder(9L, 3L, inicio, 4, "Cambiar el cristal");

        verify(repairOrderDao).insert(3L, 5L, 9L, "Cambiar el cristal", 4, LUNES_10H, inicio, fin);
    }

    @Test
    void abrirOrdenDentroDelMinutoActualEmpiezaAhora() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        LocalDateTime ahora = LUNES_10H.plusSeconds(30);
        service = servicioA(ahora);
        LocalDateTime inicio = LUNES_10H;
        when(repairOrderDao.insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any())).thenReturn(7L);

        service.openRepairOrder(9L, 3L, inicio, 1, "Cambiar el cristal");

        verify(repairOrderDao).insert(3L, 5L, 9L, "Cambiar el cristal", 1, ahora, ahora, ahora.plusHours(1));
    }

    @Test
    void abrirOrdenEnElPasadoFalla() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H.minusMinutes(5), 4, "Cambiar el cristal"));

        assertEquals("repair.startInPast", e.getKey());
        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void abrirOrdenSinFechaFalla() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, null, 4, "Cambiar el cristal"));

        assertEquals("repair.startRequired", e.getKey());
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.NullSource
    @ValueSource(ints = {0, -1, 1000})
    void abrirOrdenConHorasInvalidasFalla(Integer horas) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H, horas, "Cambiar el cristal"));

        assertEquals("repair.invalidHours", e.getKey());
        verifyNoInteractions(repairOrderDao);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void abrirOrdenSinAccionesFalla(String acciones) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H, 4, acciones));

        assertEquals("repair.actionsRequired", e.getKey());
        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void abrirOrdenNoAsignadoDaForbidden() {
        when(ticketDao.isAssignedTo(3L, 9L)).thenReturn(false);

        ForbiddenException e = assertThrows(ForbiddenException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H, 4, "Cambiar el cristal"));

        assertEquals("forbidden", e.getKey());
        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void abrirOrdenDeTicketCerradoFalla() {
        asignadoA(9L, TicketStatus.CLOSED);

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H, 4, "Cambiar el cristal"));

        assertEquals("ticket.alreadyClosed", e.getKey());
        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void abrirOrdenSiYaHayUnaSinTerminarFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H.plusDays(1), 4, "Cambiar el cristal"));

        assertEquals("repair.alreadyOpen", e.getKey());
        verify(repairOrderDao, never()).insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any());
    }

    @Test
    void abrirOrdenSolapadaConOtraDeLaInstalacionFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        when(repairOrderDao.findBlockingBetween(5L, LUNES_10H, FIN_ORDEN))
                .thenReturn(List.of(orden(8L, 2, LUNES_10H, LUNES_10H.plusHours(2))));

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.openRepairOrder(9L, 3L, LUNES_10H, 4, "Cambiar el cristal"));

        assertEquals("repair.facilityInRepair", e.getKey());
        verify(repairOrderDao, never()).insert(anyLong(), anyLong(), anyLong(), any(), anyInt(), any(), any(), any());
        verifyNoInteractions(bookingService, courseService, rentalService);
    }

    @Test
    void ampliarOrdenRecalculaElFinYCancelaElTramoNuevo() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        LocalDateTime nuevoFin = LUNES_10H.plusHours(6);
        when(repairOrderDao.extend(7L, 6, nuevoFin, LUNES_10H)).thenReturn(1);
        when(bookingService.cancelBookingsForRepair(5L, FIN_ORDEN, nuevoFin)).thenReturn(3);
        when(courseService.countSessionsAffectedByExtension(5L, FIN_ORDEN, nuevoFin)).thenReturn(2);
        when(rentalService.cancelForRepair(5L, 3L, FIN_ORDEN, nuevoFin)).thenReturn(1);

        int canceladas = service.extendRepairOrder(9L, 3L, 6);

        assertEquals(6, canceladas);
        verify(repairOrderDao).lockFacility(5L);
        verify(repairOrderDao).extend(7L, 6, nuevoFin, LUNES_10H);
        verify(ticketEventDao).newRepairExtended(new NewRepairExtendedEventDto(3L, 9L, TicketStatus.ASSIGNED,
                LUNES_10H, nuevoFin, 6));
    }

    @Test
    void previsualizarAmpliarOrdenCuentaElTramoNuevoSinAmpliar() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        LocalDateTime nuevoFin = LUNES_10H.plusHours(6);
        when(bookingService.countBookingsForRepair(5L, FIN_ORDEN, nuevoFin)).thenReturn(3);
        when(courseService.countSessionsAffectedByExtension(5L, FIN_ORDEN, nuevoFin)).thenReturn(2);
        when(rentalService.countForRepair(5L, FIN_ORDEN, nuevoFin)).thenReturn(1);

        int afectadas = service.previewExtendRepairOrder(9L, 3L, 6);

        assertEquals(6, afectadas);
        verify(repairOrderDao, never()).extend(anyLong(), anyInt(), any(), any());
        verify(bookingService, never()).cancelBookingsForRepair(anyLong(), any(), any());
        verify(rentalService, never()).cancelForRepair(anyLong(), anyLong(), any(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void ampliarOrdenCuentaSoloElHorarioDelClub() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 12, 20, 0);
        LocalDateTime finActual = LocalDateTime.of(2026, 10, 13, 8, 0).plusHours(2);
        when(repairOrderDao.findUnfinishedByTicket(3L, LUNES_10H))
                .thenReturn(Optional.of(orden(7L, 4, inicio, finActual)));
        when(repairOrderDao.extend(anyLong(), anyInt(), any(), any())).thenReturn(1);

        service.extendRepairOrder(9L, 3L, 18);

        verify(repairOrderDao).extend(7L, 18, LocalDateTime.of(2026, 10, 14, 10, 0), LUNES_10H);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 4})
    void ampliarOrdenSinAumentarElTiempoFalla(int horas) {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();

        ValidationException e = assertThrows(ValidationException.class, () -> service.extendRepairOrder(9L, 3L, horas));

        assertEquals("repair.mustExtend", e.getKey());
        verify(repairOrderDao, never()).extend(anyLong(), anyInt(), any(), any());
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.NullSource
    @ValueSource(ints = {0, 1000})
    void ampliarOrdenConHorasInvalidasFalla(Integer horas) {
        ValidationException e = assertThrows(ValidationException.class, () -> service.extendRepairOrder(9L, 3L, horas));

        assertEquals("repair.invalidHours", e.getKey());
        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void ampliarOrdenSinOrdenFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);

        ValidationException e = assertThrows(ValidationException.class, () -> service.extendRepairOrder(9L, 3L, 6));

        assertEquals("repair.notOpen", e.getKey());
        verify(repairOrderDao, never()).extend(anyLong(), anyInt(), any(), any());
    }

    @Test
    void ampliarOrdenNoAsignadoDaForbidden() {
        when(ticketDao.isAssignedTo(3L, 9L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.extendRepairOrder(9L, 3L, 6));

        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void ampliarOrdenQueChocaConOtraFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        LocalDateTime nuevoFin = LUNES_10H.plusHours(6);
        when(repairOrderDao.findBlockingBetween(5L, FIN_ORDEN, nuevoFin))
                .thenReturn(List.of(orden(8L, 2, FIN_ORDEN, FIN_ORDEN.plusHours(2))));

        ValidationException e = assertThrows(ValidationException.class, () -> service.extendRepairOrder(9L, 3L, 6));

        assertEquals("repair.facilityInRepair", e.getKey());
        verify(repairOrderDao, never()).extend(anyLong(), anyInt(), any(), any());
        verifyNoInteractions(bookingService, courseService);
    }

    @Test
    void cerrarOrdenLaTerminaAhora() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        when(repairOrderDao.close(7L, 9L, LUNES_10H)).thenReturn(1);

        service.closeRepairOrder(9L, 3L);

        verify(repairOrderDao).close(7L, 9L, LUNES_10H);
        verify(ticketEventDao).newRepairClosed(new NewRepairClosedEventDto(3L, 9L, TicketStatus.ASSIGNED,
                LUNES_10H, LUNES_10H));
    }

    @Test
    void cerrarUnaOrdenProgramadaLaCancelaYLoRegistra() throws Exception {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenProgramada();
        when(repairOrderDao.close(7L, 9L, LUNES_10H)).thenReturn(1);

        service.closeRepairOrder(9L, 3L);

        verify(ticketEventDao).newRepairClosed(new NewRepairClosedEventDto(3L, 9L, TicketStatus.ASSIGNED,
                LUNES_10H.plusDays(1), LUNES_10H));
    }

    @Test
    void cerrarOrdenQueYaHabiaTerminadoFallaYNoLoRegistra() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        when(repairOrderDao.close(7L, 9L, LUNES_10H)).thenReturn(0);

        ValidationException e = assertThrows(ValidationException.class, () -> service.closeRepairOrder(9L, 3L));

        assertEquals("repair.notOpen", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void unAdminQueNoEsElAsignadoNoPuedeCerrarLaOrden() {
        when(ticketDao.isAssignedTo(3L, 1L)).thenReturn(false);
        esAdmin(1L);
        existeTicket(TicketStatus.ASSIGNED, 9L);
        ordenEnCurso();

        assertThrows(ForbiddenException.class, () -> service.closeRepairOrder(1L, 3L));

        verify(repairOrderDao, never()).close(anyLong(), anyLong(), any());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void unAdminAsignadoPuedeCerrarLaOrden() throws Exception {
        esAdmin(1L);
        asignadoA(1L, TicketStatus.ASSIGNED);
        ordenEnCurso();
        when(repairOrderDao.close(7L, 1L, LUNES_10H)).thenReturn(1);

        service.closeRepairOrder(1L, 3L);

        verify(repairOrderDao).close(7L, 1L, LUNES_10H);
    }

    @Test
    void cerrarOrdenSinSerAsignadoDaForbidden() {
        when(ticketDao.isAssignedTo(3L, 9L)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> service.closeRepairOrder(9L, 3L));

        verifyNoInteractions(repairOrderDao);
    }

    @Test
    void cerrarOrdenSinOrdenFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);

        ValidationException e = assertThrows(ValidationException.class, () -> service.closeRepairOrder(9L, 3L));

        assertEquals("repair.notOpen", e.getKey());
        verify(repairOrderDao, never()).close(anyLong(), anyLong(), any());
    }

    @Test
    void comentarConUnaOrdenEnCursoFalla() {
        ticketVisible(TicketStatus.ASSIGNED);
        incidenciaEnReparacion();

        ValidationException e = assertThrows(ValidationException.class, () -> service.comment(9L, 3L, "Hola"));

        assertEquals("ticket.inRepair", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void comentarConUnaOrdenProgramadaFalla() {
        ticketVisible(TicketStatus.ASSIGNED);
        reportadoPor(9L);
        ordenProgramada();

        ValidationException e = assertThrows(ValidationException.class, () -> service.comment(9L, 3L, "Hola"));

        assertEquals("ticket.inRepair", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void comentarSinOrdenDeReparacionSeHaceConNormalidad() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);
        reportadoPor(9L);

        service.comment(9L, 3L, "Hola");

        verify(ticketEventDao).newCommented(argThat(e -> e.ticketId() == 3L && "Hola".equals(e.comment())));
    }

    @Test
    void reportarSobreUnaIncidenciaConOrdenProgramadaFalla() {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        ordenProgramada();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null)));

        assertEquals("ticket.inRepair", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    // ---------- Historial de las órdenes de reparación ----------

    private static TicketEventDto apertura(LocalDateTime cuando, LocalDateTime inicio, LocalDateTime fin) {
        return new TicketEventDto(50L, TicketEventType.REPAIR_OPENED, TicketStatus.ASSIGNED, TicketStatus.ASSIGNED,
                "Cambiar el cristal", cuando, 3L, 9L, null, null, null, inicio, fin, 4);
    }

    private List<TicketEventType> tiposDelHistorial() throws Exception {
        return service.getEventsFromTicket(9L, 3L).events().stream().map(TicketEventDto::type).toList();
    }

    @Test
    void historialIncluyeElInicioDeUnaOrdenEnCursoSinSuFin() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);
        LocalDateTime inicio = LUNES_10H.minusHours(1);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(apertura(inicio.minusDays(1), inicio, FIN_ORDEN)));
        when(repairOrderDao.findByTicket(3L)).thenReturn(List.of(orden(7L, 4, inicio, FIN_ORDEN)));

        List<TicketEventDto> eventos = service.getEventsFromTicket(9L, 3L).events();

        assertEquals(List.of(TicketEventType.REPAIR_OPENED, TicketEventType.REPAIR_STARTED),
                eventos.stream().map(TicketEventDto::type).toList());
        TicketEventDto inicioOrden = eventos.get(1);
        assertEquals(inicio, inicioOrden.createdAt());
        assertNull(inicioOrden.actorId());
    }

    @Test
    void historialNoIncluyeNadaCalculadoDeUnaOrdenProgramada() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);
        LocalDateTime inicio = LUNES_10H.plusDays(1);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(apertura(LUNES_10H.minusHours(1), inicio, inicio.plusHours(4))));
        when(repairOrderDao.findByTicket(3L)).thenReturn(List.of(orden(7L, 4, inicio, inicio.plusHours(4))));

        assertEquals(List.of(TicketEventType.REPAIR_OPENED), tiposDelHistorial());
    }

    @Test
    void historialIncluyeElFinDeUnaOrdenQueTerminoSola() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);
        LocalDateTime inicio = LUNES_10H.minusDays(1);
        LocalDateTime fin = inicio.plusHours(4);
        TicketEventDto comentario = new TicketEventDto(60L, TicketEventType.COMMENTED, TicketStatus.ASSIGNED,
                TicketStatus.ASSIGNED, "Ya está", fin.plusHours(1), 3L, 9L, null, null, null, null, null, null);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(apertura(inicio, inicio, fin), comentario));
        when(repairOrderDao.findByTicket(3L)).thenReturn(List.of(orden(7L, 4, inicio, fin)));

        List<TicketEventDto> eventos = service.getEventsFromTicket(9L, 3L).events();

        assertEquals(List.of(TicketEventType.REPAIR_OPENED, TicketEventType.REPAIR_STARTED,
                        TicketEventType.REPAIR_FINISHED, TicketEventType.COMMENTED),
                eventos.stream().map(TicketEventDto::type).toList());
        assertEquals(fin, eventos.get(2).createdAt());
    }

    @Test
    void historialDeUnaOrdenCerradaAManoNoIncluyeSuFinEstimado() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);
        LocalDateTime inicio = LUNES_10H.minusDays(1);
        LocalDateTime cierre = inicio.plusHours(1);
        TicketEventDto cerrada = new TicketEventDto(51L, TicketEventType.REPAIR_CLOSED, TicketStatus.ASSIGNED,
                TicketStatus.ASSIGNED, null, cierre, 3L, 9L, null, null, null, inicio, cierre, null);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(apertura(inicio.minusHours(1), inicio, inicio.plusHours(4)), cerrada));
        when(repairOrderDao.findByTicket(3L)).thenReturn(List.of(new RepairOrderDto(7L, 3L, 5L, 9L, "Cambiar el cristal",
                4, inicio.minusHours(1), inicio, inicio.plusHours(4), cierre, 9L)));

        assertEquals(List.of(TicketEventType.REPAIR_OPENED, TicketEventType.REPAIR_STARTED,
                TicketEventType.REPAIR_CLOSED), tiposDelHistorial());
    }

    @Test
    void historialDeUnaOrdenCanceladaAntesDeEmpezarNoIncluyeSuInicio() throws Exception {
        ticketVisible(TicketStatus.ASSIGNED);
        LocalDateTime abierta = LUNES_10H.minusDays(2);
        LocalDateTime inicio = LUNES_10H.minusDays(1);
        LocalDateTime cierre = abierta.plusHours(1);
        TicketEventDto cerrada = new TicketEventDto(51L, TicketEventType.REPAIR_CLOSED, TicketStatus.ASSIGNED,
                TicketStatus.ASSIGNED, null, cierre, 3L, 9L, null, null, null, inicio, cierre, null);
        when(ticketEventDao.getLinkedTo(3L)).thenReturn(List.of(apertura(abierta, inicio, inicio.plusHours(4)), cerrada));
        when(repairOrderDao.findByTicket(3L)).thenReturn(List.of(new RepairOrderDto(7L, 3L, 5L, 9L, "Cambiar el cristal",
                4, abierta, inicio, inicio.plusHours(4), cierre, 9L)));

        assertEquals(List.of(TicketEventType.REPAIR_OPENED, TicketEventType.REPAIR_CLOSED), tiposDelHistorial());
    }

    @Test
    void cerrarIncidenciaConUnaOrdenEnCursoFalla() {
        asignadoA(9L, TicketStatus.ASSIGNED);
        incidenciaEnReparacion();

        ValidationException e = assertThrows(ValidationException.class, () -> service.close(9L, 3L, "Arreglado"));

        assertEquals("ticket.inRepair", e.getKey());
        verify(ticketDao, never()).changeStatus(anyLong(), any());
    }

    @Test
    void reportarSobreUnaIncidenciaConOrdenEnCursoFalla() {
        when(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 5L))
                .thenReturn(Optional.of(ticket(3L, TicketStatus.ASSIGNED)));
        incidenciaEnReparacion();

        ValidationException e = assertThrows(ValidationException.class,
                () -> service.report(10L, new NewTicketDto(TicketType.INCIDENT, 5L, "Desc", null)));

        assertEquals("ticket.inRepair", e.getKey());
        verifyNoInteractions(ticketEventDao);
    }

    @Test
    void lasIncidenciasEnReparacionSeConsultanConLaHoraActual() {
        when(repairOrderDao.findTicketIdsInRepair(LUNES_10H)).thenReturn(Set.of(3L));

        assertEquals(Set.of(3L), service.getTicketIdsInRepair());
    }
}
