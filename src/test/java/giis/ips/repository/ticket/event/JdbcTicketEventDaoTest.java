package giis.ips.repository.ticket.event;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.ticket.TicketStatus;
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
import giis.ips.repository.ticket.JdbcTicketDao;
import giis.ips.service.ticket.TicketDao;
import giis.ips.service.ticket.TicketEventDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcTicketEventDao.class, JdbcTicketDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/tickets-test-data.sql"})
public class JdbcTicketEventDaoTest {
    @Autowired private TicketEventDao eventDao;
    @Autowired private TicketDao ticketDao;

    @Test
    void getLinkedToDevuelveSoloLosEventosDelTicket() {
        assertEquals(Set.of(5L, 6L, 7L), Set.copyOf(ids(eventDao.getLinkedTo(3))));
    }

    @Test
    void getLinkedToDevuelveEventosEnOrdenCronologico() {
        assertEquals(List.of(5L, 6L, 7L), ids(eventDao.getLinkedTo(3)));
    }

    @Test
    void getLinkedToMapeaTodosLosCampos() {
        TicketEventDto evento = buscar(2, 4);

        assertEquals(TicketEventType.ASSIGNED, evento.type());
        assertEquals(TicketStatus.OPEN, evento.from());
        assertEquals(TicketStatus.ASSIGNED, evento.to());
        assertNull(evento.comment());
        assertNotNull(evento.createdAt());
        assertEquals(2L, evento.ticketId());
        assertEquals(1L, evento.actorId());
        assertNull(evento.previousAssigneeId());
        assertEquals(3L, evento.newAssigneeId());
        assertNull(evento.poolMeasurementId());
    }

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 11, 10, 10, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 11, 10, 14, 0);

    @Test
    void newRepairOpenedGuardaLasAccionesElPeriodoYLasHoras() {
        TicketEventDto evento = buscar(2, eventDao.newRepairOpened(
                new NewRepairOpenedEventDto(2, 3, TicketStatus.ASSIGNED, "Cambiar el cristal", INICIO, FIN, 4)));

        assertEquals(TicketEventType.REPAIR_OPENED, evento.type());
        assertEquals(TicketStatus.ASSIGNED, evento.from());
        assertEquals(TicketStatus.ASSIGNED, evento.to());
        assertEquals("Cambiar el cristal", evento.comment());
        assertEquals(3L, evento.actorId());
        assertEquals(INICIO, evento.repairStartsAt());
        assertEquals(FIN, evento.repairEndsAt());
        assertEquals(4, evento.repairHours());
    }

    @Test
    void newRepairExtendedGuardaElNuevoFinYLasNuevasHoras() {
        TicketEventDto evento = buscar(2, eventDao.newRepairExtended(
                new NewRepairExtendedEventDto(2, 3, TicketStatus.ASSIGNED, INICIO, FIN.plusHours(2), 6)));

        assertEquals(TicketEventType.REPAIR_EXTENDED, evento.type());
        assertNull(evento.comment());
        assertEquals(INICIO, evento.repairStartsAt());
        assertEquals(FIN.plusHours(2), evento.repairEndsAt());
        assertEquals(6, evento.repairHours());
    }

    @Test
    void newRepairClosedGuardaCuandoSeCerroSinHoras() {
        TicketEventDto evento = buscar(2, eventDao.newRepairClosed(
                new NewRepairClosedEventDto(2, 1, TicketStatus.ASSIGNED, INICIO, INICIO.plusHours(1))));

        assertEquals(TicketEventType.REPAIR_CLOSED, evento.type());
        assertEquals(1L, evento.actorId());
        assertEquals(INICIO, evento.repairStartsAt());
        assertEquals(INICIO.plusHours(1), evento.repairEndsAt());
        assertNull(evento.repairHours());
    }

    @Test
    void losEventosQueNoSonDeReparacionNoTienenDatosDeReparacion() {
        TicketEventDto evento = buscar(2, 4);

        assertNull(evento.repairStartsAt());
        assertNull(evento.repairEndsAt());
        assertNull(evento.repairHours());
    }

    @Test
    void newUnassignedGuardaElAnteriorAsignadoYVuelveAOpen() {
        TicketEventDto evento = buscar(2, eventDao.newUnassigned(
                new NewUnassignedEventDto(2, 1, TicketStatus.ASSIGNED, 3)));

        assertEquals(TicketEventType.ASSIGNED, evento.type());
        assertEquals(TicketStatus.ASSIGNED, evento.from());
        assertEquals(TicketStatus.OPEN, evento.to());
        assertEquals(3L, evento.previousAssigneeId());
        assertNull(evento.newAssigneeId());
    }

    @Test
    void getLinkedToMapeaMedicionDePiscina() {
        assertEquals(1L, buscar(3, 5).poolMeasurementId());
    }

    @Test
    void getLinkedToMapeaFromStatusNullEnCreacion() {
        assertNull(buscar(1, 1).from());
    }

    @Test
    void getLinkedToTicketInexistenteDevuelveVacio() {
        assertTrue(eventDao.getLinkedTo(999).isEmpty());
    }

    @Test
    void getCreationEventDevuelveElEventoCreated() {
        TicketEventDto evento = eventDao.getCreationEvent(1).orElseThrow();

        assertEquals(1L, evento.id());
        assertEquals(TicketEventType.CREATED, evento.type());
    }

    @Test
    void getCreationEventDevuelveActorComentarioYMedicion() {
        TicketEventDto evento = eventDao.getCreationEvent(3).orElseThrow();

        assertEquals(2L, evento.actorId());
        assertEquals("pH fuera de rango", evento.comment());
        assertEquals(1L, evento.poolMeasurementId());
    }

    @Test
    void getCreationEventTicketInexistenteDevuelveVacio() {
        assertTrue(eventDao.getCreationEvent(999).isEmpty());
    }

    @Test
    void isReporterDelCreador() {
        assertTrue(eventDao.isReporter(1, 2));
    }

    @Test
    void isReporterDeQuienLaReportaDespues() {
        assertTrue(eventDao.isReporter(1, 3));
    }

    @Test
    void isReporterFalsoParaElAsignadoQueNoLaReporto() {
        assertFalse(eventDao.isReporter(1, 5));
    }

    @Test
    void isReporterFalsoSiReportoOtroTicket() {
        assertFalse(eventDao.isReporter(2, 2));
    }

    @Test
    void fetchTicketIdsReportedByIncluyeLosCreadosYNoOtrosEventos() {
        assertEquals(Set.of(1L, 3L), eventDao.fetchTicketIdsReportedBy(2));
    }

    @Test
    void fetchTicketIdsReportedByIncluyeLosReportadosDespues() {
        assertEquals(Set.of(1L), eventDao.fetchTicketIdsReportedBy(3));
    }

    @Test
    void fetchTicketIdsReportedByDeQuienNoHaReportadoNadaEsVacio() {
        assertTrue(eventDao.fetchTicketIdsReportedBy(5).isEmpty());
    }

    @Test
    void newCreatedDevuelveIdNuevo() {
        long id = eventDao.newCreated(new NewCreatedEventDto(4, 5, "Nuevo", null));

        assertTrue(ids(eventDao.getLinkedTo(4)).contains(id));
        assertFalse(Set.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 10L, 11L, 12L, 13L, 14L).contains(id));
    }

    @Test
    void newCreatedGuardaTipoActorYComentario() {
        TicketEventDto evento = buscar(4, eventDao.newCreated(new NewCreatedEventDto(4, 5, "Nuevo", null)));

        assertEquals(TicketEventType.CREATED, evento.type());
        assertEquals(5L, evento.actorId());
        assertEquals("Nuevo", evento.comment());
    }

    @Test
    void newCreatedDejaElTicketEnOpen() {
        TicketEventDto evento = buscar(4, eventDao.newCreated(new NewCreatedEventDto(4, 5, "Nuevo", null)));

        assertNull(evento.from());
        assertEquals(TicketStatus.OPEN, evento.to());
    }

    @Test
    void newCreatedConMedicion() {
        assertEquals(2L, buscar(1, eventDao.newCreated(new NewCreatedEventDto(1, 2, "Medicion", 2L))).poolMeasurementId());
    }

    @Test
    void newCreatedSinMedicion() {
        assertNull(buscar(4, eventDao.newCreated(new NewCreatedEventDto(4, 5, "Nuevo", null))).poolMeasurementId());
    }

    @Test
    void newCreatedSinComentario() {
        assertNull(buscar(4, eventDao.newCreated(new NewCreatedEventDto(4, 5, null, null))).comment());
    }

    @Test
    void newCreatedRellenaCreatedAt() {
        assertNotNull(buscar(4, eventDao.newCreated(new NewCreatedEventDto(4, 5, "Nuevo", null))).createdAt());
    }

    @Test
    void newCreatedEnTicketInexistenteFalla() {
        assertThrows(DataIntegrityViolationException.class, () -> eventDao.newCreated(new NewCreatedEventDto(999, 5, "Nuevo", null)));
    }

    @Test
    void newReportedGuardaTipoReportedYComentario() {
        TicketEventDto evento = buscar(4, eventDao.newReported(new NewReportedEventDto(4, 5, TicketStatus.OPEN, "Sigue rota", null)));

        assertEquals(TicketEventType.REPORTED, evento.type());
        assertEquals(5L, evento.actorId());
        assertEquals("Sigue rota", evento.comment());
    }

    @Test
    void newReportedNoCambiaElEstado() {
        TicketEventDto evento = buscar(5, eventDao.newReported(new NewReportedEventDto(5, 5, TicketStatus.PENDING_RESPONSE, "Sigue rota", null)));

        assertEquals(TicketStatus.PENDING_RESPONSE, evento.from());
        assertEquals(TicketStatus.PENDING_RESPONSE, evento.to());
    }

    @Test
    void newReportedConMedicion() {
        assertEquals(2L, buscar(1, eventDao.newReported(new NewReportedEventDto(1, 5, TicketStatus.OPEN, "Medicion", 2L))).poolMeasurementId());
    }

    @Test
    void newReportedHaceVisibleElTicket() {
        eventDao.newReported(new NewReportedEventDto(4, 4, TicketStatus.ASSIGNED, "Sigue rota", null));

        assertTrue(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(4, 4).isPresent());
    }

    @Test
    void newCommentedGuardaFromToYComentario() {
        TicketEventDto evento = buscar(5,
                eventDao.newCommented(new NewCommentedEventDto(5, 2, TicketStatus.ASSIGNED, TicketStatus.PENDING_RESPONSE, "Pedida")));

        assertEquals(TicketEventType.COMMENTED, evento.type());
        assertEquals(TicketStatus.ASSIGNED, evento.from());
        assertEquals(TicketStatus.PENDING_RESPONSE, evento.to());
        assertEquals("Pedida", evento.comment());
    }

    @Test
    void newCommentedSinCambioDeEstado() {
        TicketEventDto evento = buscar(1, eventDao.newCommented(new NewCommentedEventDto(1, 2, TicketStatus.OPEN, TicketStatus.OPEN, "Hola")));

        assertEquals(TicketStatus.OPEN, evento.from());
        assertEquals(TicketStatus.OPEN, evento.to());
    }

    @Test
    void newCommentedNoTieneAsignadosNiMedicion() {
        TicketEventDto evento = buscar(1, eventDao.newCommented(new NewCommentedEventDto(1, 2, TicketStatus.OPEN, TicketStatus.OPEN, "Hola")));

        assertNull(evento.previousAssigneeId());
        assertNull(evento.newAssigneeId());
        assertNull(evento.poolMeasurementId());
    }

    @Test
    void newAssignedGuardaAsignadoAnteriorYNuevo() {
        TicketEventDto evento = buscar(2, eventDao.newAssigned(new NewAssignedEventDto(2, 1L, TicketStatus.ASSIGNED, 3L, 2L)));

        assertEquals(TicketEventType.ASSIGNED, evento.type());
        assertEquals(1L, evento.actorId());
        assertEquals(3L, evento.previousAssigneeId());
        assertEquals(2L, evento.newAssigneeId());
    }

    @Test
    void newAssignedSinActorLoGuardaComoSistema() {
        TicketEventDto evento = buscar(5, eventDao.newAssigned(new NewAssignedEventDto(5, null, TicketStatus.OPEN, null, 3L)));

        assertNull(evento.actorId());
        assertEquals(3L, evento.newAssigneeId());
    }

    @Test
    void newAssignedDejaToStatusEnAssigned() {
        TicketEventDto evento = buscar(5, eventDao.newAssigned(new NewAssignedEventDto(5, 1L, TicketStatus.PENDING_RESPONSE, 2L, 3L)));

        assertEquals(TicketStatus.PENDING_RESPONSE, evento.from());
        assertEquals(TicketStatus.ASSIGNED, evento.to());
    }

    @Test
    void newAssignedConAsignadoInexistenteFalla() {
        assertThrows(DataIntegrityViolationException.class,
                () -> eventDao.newAssigned(new NewAssignedEventDto(2, 1L, TicketStatus.ASSIGNED, 3L, 999L)));
    }

    @Test
    void newClosedGuardaEventoCerradoSinComentario() {
        TicketEventDto evento = buscar(2, eventDao.newClosed(new NewClosedEventDto(2, 3, TicketStatus.ASSIGNED)));

        assertEquals(TicketEventType.CLOSED, evento.type());
        assertEquals(3L, evento.actorId());
        assertEquals(TicketStatus.ASSIGNED, evento.from());
        assertEquals(TicketStatus.CLOSED, evento.to());
        assertNull(evento.comment());
    }

    @Test
    void newClosedNoTieneAsignadosNiMedicion() {
        TicketEventDto evento = buscar(2, eventDao.newClosed(new NewClosedEventDto(2, 3, TicketStatus.ASSIGNED)));

        assertNull(evento.previousAssigneeId());
        assertNull(evento.newAssigneeId());
        assertNull(evento.poolMeasurementId());
    }

    @Test
    void newInfoRequestedGuardaCambioDeEstadoAPendingResponseSinComentario() {
        TicketEventDto evento = buscar(2, eventDao.newInfoRequested(new NewInfoRequestedEventDto(2, 3, TicketStatus.ASSIGNED)));

        assertEquals(TicketEventType.STATUS_CHANGED, evento.type());
        assertEquals(3L, evento.actorId());
        assertEquals(TicketStatus.ASSIGNED, evento.from());
        assertEquals(TicketStatus.PENDING_RESPONSE, evento.to());
        assertNull(evento.comment());
    }

    @Test
    void newInfoRequestedNoTieneAsignadosNiMedicion() {
        TicketEventDto evento = buscar(2, eventDao.newInfoRequested(new NewInfoRequestedEventDto(2, 3, TicketStatus.ASSIGNED)));

        assertNull(evento.previousAssigneeId());
        assertNull(evento.newAssigneeId());
        assertNull(evento.poolMeasurementId());
    }

    @Test
    void newStatusChangedGuardaElCambioEntreLosEstadosIndicados() {
        TicketEventDto evento = buscar(3, eventDao.newStatusChanged(
                new NewStatusChangedEventDto(3, 1, TicketStatus.CLOSED, TicketStatus.OPEN)));

        assertEquals(TicketEventType.STATUS_CHANGED, evento.type());
        assertEquals(1L, evento.actorId());
        assertEquals(TicketStatus.CLOSED, evento.from());
        assertEquals(TicketStatus.OPEN, evento.to());
        assertNull(evento.comment());
    }

    @Test
    void newStatusChangedNoTieneAsignadosNiMedicion() {
        TicketEventDto evento = buscar(3, eventDao.newStatusChanged(
                new NewStatusChangedEventDto(3, 1, TicketStatus.CLOSED, TicketStatus.ASSIGNED)));

        assertNull(evento.previousAssigneeId());
        assertNull(evento.newAssigneeId());
        assertNull(evento.poolMeasurementId());
    }

    @Test
    void newInfoAnsweredGuardaCambioDeEstadoAAssignedSinComentarioNiActor() {
        TicketEventDto evento = buscar(2, eventDao.newInfoAnswered(new NewInfoAnsweredEventDto(2, null, TicketStatus.PENDING_RESPONSE)));

        assertEquals(TicketEventType.STATUS_CHANGED, evento.type());
        assertNull(evento.actorId());
        assertEquals(TicketStatus.PENDING_RESPONSE, evento.from());
        assertEquals(TicketStatus.ASSIGNED, evento.to());
        assertNull(evento.comment());
    }

    @Test
    void newInfoAnsweredNoTieneAsignadosNiMedicion() {
        TicketEventDto evento = buscar(2, eventDao.newInfoAnswered(new NewInfoAnsweredEventDto(2, null, TicketStatus.PENDING_RESPONSE)));

        assertNull(evento.previousAssigneeId());
        assertNull(evento.newAssigneeId());
        assertNull(evento.poolMeasurementId());
    }

    @Test
    void comentarioYCierreSeListanEnOrdenDeInsercion() {
        long comentario = eventDao.newCommented(new NewCommentedEventDto(2, 3, TicketStatus.ASSIGNED, TicketStatus.ASSIGNED, "Arreglado"));
        long cierre = eventDao.newClosed(new NewClosedEventDto(2, 3, TicketStatus.ASSIGNED));

        List<Long> ids = ids(eventDao.getLinkedTo(2));
        assertEquals(List.of(comentario, cierre), ids.subList(ids.size() - 2, ids.size()));
    }

    @Test
    void variosEventosDelMismoTicketTienenIdsDistintos() {
        long primero = eventDao.newCommented(new NewCommentedEventDto(1, 2, TicketStatus.OPEN, TicketStatus.OPEN, "Uno"));
        long segundo = eventDao.newCommented(new NewCommentedEventDto(1, 2, TicketStatus.OPEN, TicketStatus.OPEN, "Dos"));

        assertNotEquals(primero, segundo);
    }

    @Test
    void actorInexistenteFalla() {
        assertThrows(DataIntegrityViolationException.class, () -> eventDao.newCreated(new NewCreatedEventDto(4, 999, "Nuevo", null)));
    }

    private TicketEventDto buscar(long ticketId, long eventId) {
        return eventDao.getLinkedTo(ticketId).stream()
                .filter(e -> e.id() == eventId)
                .findFirst()
                .orElseThrow();
    }

    private static List<Long> ids(List<TicketEventDto> eventos) {
        return eventos.stream().map(TicketEventDto::id).toList();
    }
}
