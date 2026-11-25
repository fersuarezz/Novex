package giis.ips.repository.repair;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.repair.RepairOrderDto;
import giis.ips.service.repair.RepairOrderDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcRepairOrderDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/tickets-test-data.sql"})
class JdbcRepairOrderDaoTest {

    private static final LocalDateTime ABIERTA = LocalDateTime.of(2026, 11, 10, 8, 0);
    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 11, 10, 10, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 11, 10, 14, 0);

    @Autowired
    private RepairOrderDao dao;

    private long ordenEnLaPiscina() {
        return dao.insert(1, 1, 5, "Cambiar el cristal", 4, ABIERTA, INICIO, FIN);
    }

    @Test
    void insertGuardaLaOrdenSinCerrar() {
        long id = ordenEnLaPiscina();

        RepairOrderDto orden = dao.findUnfinishedByTicket(1, INICIO).orElseThrow();

        assertEquals(id, orden.id());
        assertEquals(1, orden.ticketId());
        assertEquals(1, orden.facilityId());
        assertEquals(5L, orden.openedBy());
        assertEquals("Cambiar el cristal", orden.actions());
        assertEquals(4, orden.estimatedHours());
        assertEquals(ABIERTA, orden.openedAt());
        assertEquals(INICIO, orden.startsAt());
        assertEquals(FIN, orden.expectedEndAt());
        assertNull(orden.closedAt());
        assertNull(orden.closedBy());
    }

    @Test
    void unaOrdenProgramadaCuentaComoSinTerminar() {
        ordenEnLaPiscina();

        assertTrue(dao.findUnfinishedByTicket(1, INICIO.minusHours(1)).isPresent());
        assertTrue(dao.findUnfinishedByTicket(1, FIN.minusMinutes(1)).isPresent());
    }

    @Test
    void unaOrdenProgramadaNoEstaEnReparacionHastaQueEmpieza() {
        ordenEnLaPiscina();

        assertFalse(dao.findTicketIdsInRepair(INICIO.minusMinutes(1)).contains(1L));
        assertTrue(dao.findTicketIdsInRepair(INICIO).contains(1L));
        assertTrue(dao.findTicketIdsInRepair(FIN.minusMinutes(1)).contains(1L));
        assertFalse(dao.findTicketIdsInRepair(FIN).contains(1L));
    }

    @Test
    void unaOrdenCerradaAntesDeTiempoDejaDeEstarEnReparacion() {
        long id = ordenEnLaPiscina();
        dao.close(id, 5, INICIO.plusHours(1));

        assertFalse(dao.findTicketIdsInRepair(INICIO.plusHours(2)).contains(1L));
    }

    @Test
    void soloEstaEnReparacionLaIncidenciaDeLaOrden() {
        ordenEnLaPiscina();

        assertFalse(dao.findTicketIdsInRepair(INICIO).contains(2L));
    }

    @Test
    void findByTicketDevuelveTodasLasOrdenesDeLaIncidenciaOrdenadasPorInicio() {
        long segunda = dao.insert(1, 1, 5, "Repasar juntas", 2, ABIERTA, FIN.plusDays(1), FIN.plusDays(1).plusHours(2));
        long primera = ordenEnLaPiscina();
        dao.close(primera, 5, INICIO.plusHours(1));

        List<RepairOrderDto> ordenes = dao.findByTicket(1);

        assertEquals(List.of(primera, segunda), ordenes.stream().map(RepairOrderDto::id).toList());
        assertEquals(INICIO.plusHours(1), ordenes.get(0).closedAt());
        assertTrue(dao.findByTicket(2).isEmpty());
    }

    @Test
    void laOrdenTerminaSolaEnElFinEstimado() {
        ordenEnLaPiscina();

        assertEquals(Optional.empty(), dao.findUnfinishedByTicket(1, FIN));
        assertEquals(Optional.empty(), dao.findUnfinishedByTicket(1, FIN.plusHours(1)));
    }

    @Test
    void soloLaOrdenDeLaIncidenciaPedidaSeEncuentra() {
        ordenEnLaPiscina();

        assertEquals(Optional.empty(), dao.findUnfinishedByTicket(2, INICIO));
    }

    @Test
    void findBlockingBetweenIncluyeElInicioYExcluyeElFinDeLaOrden() {
        long id = ordenEnLaPiscina();

        assertEquals(List.of(id), ids(dao.findBlockingBetween(1, FIN.minusMinutes(1), FIN.plusHours(2))));
        assertEquals(List.of(id), ids(dao.findBlockingBetween(1, INICIO.minusHours(2), INICIO.plusMinutes(1))));
        assertTrue(dao.findBlockingBetween(1, FIN, FIN.plusHours(2)).isEmpty());
        assertTrue(dao.findBlockingBetween(1, INICIO.minusHours(2), INICIO).isEmpty());
    }

    @Test
    void findBlockingBetweenSoloDevuelveLasDeLaInstalacion() {
        ordenEnLaPiscina();

        assertTrue(dao.findBlockingBetween(2, INICIO, FIN).isEmpty());
    }

    @Test
    void cerrarLaOrdenLaTerminaEnEseMomentoYLiberaLaInstalacion() {
        long id = ordenEnLaPiscina();
        LocalDateTime cierre = LocalDateTime.of(2026, 11, 10, 12, 0);

        assertEquals(1, dao.close(id, 1, cierre));

        assertEquals(Optional.empty(), dao.findUnfinishedByTicket(1, cierre));
        assertTrue(dao.findBlockingBetween(1, cierre, FIN).isEmpty());
        assertEquals(List.of(id), ids(dao.findBlockingBetween(1, INICIO, cierre)));
    }

    @Test
    void cerrarDosVecesOCuandoYaHaTerminadoNoModificaNada() {
        long id = ordenEnLaPiscina();
        assertEquals(1, dao.close(id, 1, LocalDateTime.of(2026, 11, 10, 12, 0)));
        assertEquals(0, dao.close(id, 1, LocalDateTime.of(2026, 11, 10, 12, 30)));

        long otra = dao.insert(2, 2, 5, "Revisar", 1, ABIERTA, INICIO, INICIO.plusHours(1));
        assertEquals(0, dao.close(otra, 1, FIN));
    }

    @Test
    void ampliarCambiaElTiempoYElFinMientrasNoHayaTerminado() {
        long id = ordenEnLaPiscina();
        LocalDateTime nuevoFin = FIN.plusHours(2);

        assertEquals(1, dao.extend(id, 6, nuevoFin, INICIO));

        RepairOrderDto orden = dao.findUnfinishedByTicket(1, FIN).orElseThrow();
        assertEquals(6, orden.estimatedHours());
        assertEquals(nuevoFin, orden.expectedEndAt());
        assertEquals(List.of(id), ids(dao.findBlockingBetween(1, FIN, nuevoFin)));
    }

    @Test
    void noSePuedeAmpliarUnaOrdenCerradaOTerminada() {
        long cerrada = ordenEnLaPiscina();
        dao.close(cerrada, 1, INICIO.plusHours(1));
        long terminada = dao.insert(2, 2, 5, "Revisar", 1, ABIERTA, INICIO, INICIO.plusHours(1));

        assertEquals(0, dao.extend(cerrada, 6, FIN.plusHours(2), INICIO.plusHours(2)));
        assertEquals(0, dao.extend(terminada, 6, FIN.plusHours(2), INICIO.plusHours(2)));
    }

    @Test
    void soloLasOrdenesEnCursoPonenLaIncidenciaEnReparacion() {
        ordenEnLaPiscina();
        dao.insert(4, 2, 5, "Revisar", 2, ABIERTA, FIN.plusDays(1), FIN.plusDays(1).plusHours(2));

        assertEquals(Set.of(1L), dao.findTicketIdsInRepair(INICIO.plusHours(1)));
        assertTrue(dao.findTicketIdsInRepair(INICIO.minusMinutes(1)).isEmpty());
        assertTrue(dao.findTicketIdsInRepair(FIN).isEmpty());
    }

    @Test
    void lockFacilityNoFallaConUnaInstalacionExistente() {
        dao.lockFacility(1);
    }

    private static List<Long> ids(List<RepairOrderDto> orders) {
        return orders.stream().map(RepairOrderDto::id).toList();
    }
}
