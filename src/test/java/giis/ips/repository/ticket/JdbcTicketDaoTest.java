package giis.ips.repository.ticket;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.ticket.TicketDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.service.ticket.TicketDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcTicketDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/tickets-test-data.sql"})
public class JdbcTicketDaoTest {
    @Autowired private TicketDao ticketDao;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void fetchOpenAssignedToDevuelveLosTicketsNoCerradosDelEmpleado() {
        assertEquals(List.of(2L), idsAbiertosDe(3));
    }

    @Test
    void fetchOpenAssignedToIncluyeLosTicketsPendientesDeRespuesta() {
        assertEquals(List.of(5L), idsAbiertosDe(2));
    }

    @Test
    void fetchOpenAssignedToDeUnEmpleadoSinTicketsDevuelveListaVacia() {
        assertTrue(ticketDao.fetchOpenAssignedTo(4).isEmpty());
    }

    private List<Long> idsAbiertosDe(long employeeId) {
        return ticketDao.fetchOpenAssignedTo(employeeId).stream().map(TicketDto::id).toList();
    }

    @Test
    void findIfAlreadyReportedEncuentraTicketAbiertoDeHoyMismoTipoEInstalacion() {
        assertEquals(1L, ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 1).orElseThrow().id());
    }

    @Test
    void findIfAlreadyReportedIgnoraTicketsCerrados() {
        assertTrue(ticketDao.findIfAlreadyReported(TicketType.WATER_QUALITY, 1).isEmpty());
    }

    @Test
    void findIfAlreadyReportedIgnoraOtroTipoEnLaMismaInstalacion() {
        assertTrue(ticketDao.findIfAlreadyReported(TicketType.WATER_QUALITY, 2).isEmpty());
    }

    @Test
    void findIfAlreadyReportedIgnoraMismoTipoEnOtraInstalacion() {
        assertEquals(2L, ticketDao.findIfAlreadyReported(TicketType.MAINTENANCE, 1).orElseThrow().id());
    }

    @Test
    void findIfAlreadyReportedIgnoraTicketsAbiertosOtroDia() {
        assertTrue(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 2).isEmpty());
    }

    @Test
    void findIfAlreadyReportedConsideraReportadoUnTicketPendiente() {
        assertEquals(5L, ticketDao.findIfAlreadyReported(TicketType.MAINTENANCE, 2).orElseThrow().id());
    }

    @Test
    void hasOpenEncuentraUnTicketSinCerrarDelTipoEnLaInstalacion() {
        assertTrue(ticketDao.hasOpen(TicketType.MAINTENANCE, 1));
    }

    @Test
    void hasOpenIgnoraTicketsCerrados() {
        assertFalse(ticketDao.hasOpen(TicketType.WATER_QUALITY, 1));
    }

    @Test
    void hasOpenIgnoraOtroTipoEnLaMismaInstalacion() {
        assertFalse(ticketDao.hasOpen(TicketType.WATER_QUALITY, 2));
    }

    @Test
    void hasOpenCuentaTicketsAbiertosOtroDia() {
        assertTrue(ticketDao.hasOpen(TicketType.INCIDENT, 2));
    }

    @Test
    void hasOpenCuentaUnTicketPendiente() {
        assertTrue(ticketDao.hasOpen(TicketType.MAINTENANCE, 2));
    }

    @Test
    void hasOpenConInstalacionInexistenteDevuelveFalse() {
        assertFalse(ticketDao.hasOpen(TicketType.INCIDENT, 999));
    }

    @Test
    void findByPoolMeasurementDevuelveElTicketQueOriginoLaMedicion() {
        assertEquals(3L, ticketDao.findByPoolMeasurement(1).orElseThrow().id());
    }

    @Test
    void findByPoolMeasurementSinTicketDevuelveVacio() {
        assertTrue(ticketDao.findByPoolMeasurement(999).isEmpty());
    }

    @Test
    void findIfAlreadyReportedConInstalacionInexistenteDevuelveVacio() {
        assertTrue(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 999).isEmpty());
    }

    @Test
    void createDevuelveIdNuevo() {
        long id = ticketDao.create(TicketType.WATER_QUALITY, 2);

        assertFalse(Set.of(1L, 2L, 3L, 4L, 5L).contains(id));
    }

    @Test
    void createGuardaTipoEInstalacion() {
        TicketDto ticket = ticketDao.fetchTicket(ticketDao.create(TicketType.WATER_QUALITY, 2)).orElseThrow();

        assertEquals(TicketType.WATER_QUALITY, ticket.type());
        assertEquals(2L, ticket.facilityId());
    }

    @Test
    void createQuedaAbiertoHoySinAsignarYSinCerrar() {
        TicketDto ticket = ticketDao.fetchTicket(ticketDao.create(TicketType.WATER_QUALITY, 2)).orElseThrow();

        assertEquals(TicketStatus.OPEN, ticket.status());
        assertEquals(hoy(), ticket.openedOn());
        assertNull(ticket.assigneeId());
        assertNull(ticket.closedAt());
    }

    @Test
    void createConInstalacionInexistenteFalla() {
        assertThrows(DataIntegrityViolationException.class, () -> ticketDao.create(TicketType.INCIDENT, 999));
    }

    @Test
    void createDuplicadoAbiertoHoyFalla() {
        assertThrows(DuplicateKeyException.class, () -> ticketDao.create(TicketType.INCIDENT, 1));
    }

    @Test
    void createPermiteRepetirSiElAnteriorEstaCerrado() {
        long id = ticketDao.create(TicketType.WATER_QUALITY, 1);

        assertTrue(ticketDao.fetchTicket(id).isPresent());
    }

    @Test
    void createHaceQueFindIfAlreadyReportedLoEncuentre() {
        long id = ticketDao.create(TicketType.WATER_QUALITY, 2);

        assertEquals(id, ticketDao.findIfAlreadyReported(TicketType.WATER_QUALITY, 2).orElseThrow().id());
    }

    @Test
    void fetchTicketMapeaTodosLosCampos() {
        TicketDto ticket = ticketDao.fetchTicket(3).orElseThrow();

        assertEquals(3L, ticket.id());
        assertEquals(TicketType.WATER_QUALITY, ticket.type());
        assertEquals(TicketStatus.CLOSED, ticket.status());
        assertEquals(hoy(), ticket.openedOn());
        assertNotNull(ticket.closedAt());
        assertEquals(1L, ticket.facilityId());
        assertEquals(3L, ticket.assigneeId());
    }

    @Test
    void fetchTicketSinCerrarTieneClosedAtNull() {
        TicketDto ticket = ticketDao.fetchTicket(1).orElseThrow();

        assertEquals(5L, ticket.assigneeId());
        assertNull(ticket.closedAt());
    }

    @Test
    void fetchTicketInexistenteDevuelveVacio() {
        assertTrue(ticketDao.fetchTicket(999).isEmpty());
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToIncluyeLosAsignadosAlEmpleado() {
        assertTrue(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(3)).contains(2L));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToIncluyeLosCreadosPorElEmpleado() {
        assertTrue(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(2)).containsAll(List.of(1L, 3L)));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToIncluyeLosReportadosPorElEmpleado() {
        assertTrue(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(3)).contains(1L));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToDevuelveExactamenteLosVisibles() {
        assertEquals(Set.of(1L, 3L, 5L), Set.copyOf(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(2))));
        assertEquals(Set.of(1L, 2L, 3L), Set.copyOf(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(3))));
        assertEquals(Set.of(1L, 4L), Set.copyOf(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(5))));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToIncluyeTicketsCerrados() {
        assertTrue(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(2)).contains(3L));
        assertTrue(ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(3)).contains(3L));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToNoDuplicaSiHayVariasRelaciones() {
        List<Long> visibles = ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(3));

        assertEquals(Set.copyOf(visibles).size(), visibles.size());
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToEmpleadoSinRelacionDevuelveVacio() {
        assertTrue(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(4).isEmpty());
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToEmpleadoInexistenteDevuelveVacio() {
        assertTrue(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(999).isEmpty());
    }

    @Test
    void fetchAllTicketsDevuelveTodosOrdenadosDelMasRecienteAlMasAntiguo() {
        assertEquals(List.of(5L, 3L, 2L, 1L, 4L), ids(ticketDao.fetchAllTickets()));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToOrdenaDelMasRecienteAlMasAntiguo() {
        assertEquals(List.of(1L, 4L), ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(5)));
    }

    @Test
    void fetchTicketsCreatedReportedOrAssignedToDesempataPorIdDescendenteLosDelMismoDia() {
        assertEquals(List.of(3L, 2L, 1L), ids(ticketDao.fetchTicketsCreatedReportedOrAssignedTo(3)));
    }

    @Test
    void fetchTicketIfCreatedReportedOrAssignedToDevuelveElCreadoPorElEmpleado() {
        assertEquals(1L, ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(2, 1).orElseThrow().id());
    }

    @Test
    void fetchTicketIfCreatedReportedOrAssignedToDevuelveElReportadoPorElEmpleado() {
        assertEquals(1L, ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(3, 1).orElseThrow().id());
    }

    @Test
    void fetchTicketIfCreatedReportedOrAssignedToDevuelveElAsignadoAlEmpleado() {
        assertEquals(2L, ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(3, 2).orElseThrow().id());
    }

    @Test
    void fetchTicketIfCreatedReportedOrAssignedToNoDevuelveTicketAjenoAunqueTengaOtrosCreados() {
        assertTrue(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(2, 2).isEmpty());
    }

    @Test
    void fetchTicketIfCreatedReportedOrAssignedToTicketInexistenteDevuelveVacio() {
        assertTrue(ticketDao.fetchTicketIfCreatedReportedOrAssignedTo(2, 999).isEmpty());
    }

    @Test
    void assignToGuardaElAsignado() {
        assertEquals(1, ticketDao.assignTo(1, 4L));

        assertEquals(4L, ticketDao.fetchTicket(1).orElseThrow().assigneeId());
    }

    @Test
    void assignToCambiaElEstadoAAsignado() {
        ticketDao.assignTo(5, 3L);

        assertEquals(TicketStatus.ASSIGNED, ticketDao.fetchTicket(5).orElseThrow().status());
    }

    @Test
    void assignToReasignaUnTicketYaAsignado() {
        ticketDao.assignTo(2, 2L);

        assertEquals(2L, ticketDao.fetchTicket(2).orElseThrow().assigneeId());
    }

    @Test
    void assignToNoTocaOtrosTickets() {
        ticketDao.assignTo(1, 4L);

        assertEquals(5L, ticketDao.fetchTicket(4).orElseThrow().assigneeId());
        assertEquals(3L, ticketDao.fetchTicket(2).orElseThrow().assigneeId());
    }

    @Test
    void unAssignDejaElTicketSinAsignarYAbierto() {
        assertEquals(1, ticketDao.unAssign(2));

        TicketDto ticket = ticketDao.fetchTicket(2).orElseThrow();
        assertNull(ticket.assigneeId());
        assertEquals(TicketStatus.OPEN, ticket.status());
    }

    @Test
    void unAssignNoTocaOtrosTickets() {
        ticketDao.unAssign(2);

        assertEquals(5L, ticketDao.fetchTicket(1).orElseThrow().assigneeId());
    }

    @Test
    void unAssignTicketInexistenteNoModificaFilas() {
        assertEquals(0, ticketDao.unAssign(999));
    }

    @Test
    void assignToEmpleadoInexistenteFalla() {
        assertThrows(DataIntegrityViolationException.class, () -> ticketDao.assignTo(1, 999L));
    }

    @Test
    void assignToTicketInexistenteNoModificaFilas() {
        assertEquals(0, ticketDao.assignTo(999, 5L));
    }

    @Test
    void isAssignedToDelAsignado() {
        assertTrue(ticketDao.isAssignedTo(2, 3));
    }

    @Test
    void isAssignedToDeOtroEmpleado() {
        assertFalse(ticketDao.isAssignedTo(2, 2));
    }

    @Test
    void isAssignedToDeQuienSoloLoCreo() {
        assertFalse(ticketDao.isAssignedTo(1, 2));
    }

    @Test
    void isAssignedToDeTicketInexistente() {
        assertFalse(ticketDao.isAssignedTo(999, 3));
    }

    @ParameterizedTest
    @EnumSource(TicketStatus.class)
    void changeStatusGuardaElNuevoEstado(TicketStatus status) {
        ticketDao.changeStatus(1, status);

        assertEquals(status, ticketDao.fetchTicket(1).orElseThrow().status());
    }

    @Test
    void changeStatusNoTocaOtrosTickets() {
        ticketDao.changeStatus(1, TicketStatus.PENDING_RESPONSE);

        assertEquals(TicketStatus.ASSIGNED, ticketDao.fetchTicket(2).orElseThrow().status());
        assertEquals(TicketStatus.ASSIGNED, ticketDao.fetchTicket(4).orElseThrow().status());
    }

    @Test
    void cerrarLiberaElHuecoDeTicketAbiertoDelDia() {
        ticketDao.changeStatus(1, TicketStatus.CLOSED);

        assertTrue(ticketDao.findIfAlreadyReported(TicketType.INCIDENT, 1).isEmpty());
    }

    @Test
    void cerrarRellenaClosedAt() {
        ticketDao.changeStatus(1, TicketStatus.CLOSED);

        assertNotNull(ticketDao.fetchTicket(1).orElseThrow().closedAt());
    }

    @Test
    void changeStatusSinCerrarNoRellenaClosedAt() {
        ticketDao.changeStatus(1, TicketStatus.PENDING_RESPONSE);

        assertNull(ticketDao.fetchTicket(1).orElseThrow().closedAt());
    }

    @Test
    void changeStatusDevuelveUnaFilaModificada() {
        assertEquals(1, ticketDao.changeStatus(1, TicketStatus.CLOSED));
    }

    @Test
    void changeStatusTicketInexistenteNoModificaFilas() {
        assertEquals(0, ticketDao.changeStatus(999, TicketStatus.CLOSED));
    }

    private LocalDate hoy() {
        return jdbc.queryForObject("SELECT CURDATE()", LocalDate.class);
    }

    private static List<Long> ids(List<TicketDto> tickets) {
        return tickets.stream().map(TicketDto::id).toList();
    }
}
