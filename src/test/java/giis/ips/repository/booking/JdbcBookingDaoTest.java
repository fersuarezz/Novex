package giis.ips.repository.booking;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.booking.ActiveBooking;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.service.booking.BookingDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcBookingDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/booking-test-data.sql"})
class JdbcBookingDaoTest {

    @Autowired
    private BookingDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void findActiveByFacilityBetweenIncluyeElInicioYExcluyeElFin() {
        assertEquals(List.of(1L, 2L), ids(dao.findActiveByFacilityBetween(1,
                LocalDateTime.of(2026, 11, 10, 9, 0), LocalDateTime.of(2026, 11, 13, 0, 0))));
        assertEquals(List.of(1L), ids(dao.findActiveByFacilityBetween(1,
                LocalDateTime.of(2026, 11, 10, 9, 0), LocalDateTime.of(2026, 11, 12, 9, 0))));
    }

    @Test
    void findActiveOfClientByTypeStrictlyBetweenExcluyeLosExtremosYOtrosClientes() {
        // Beatriz (21) tiene en el gimnasio (5, tipo GYM) reservas el 9 a las 10:00, el 10 a las 12:00 y el 11 a las 00:00
        assertEquals(List.of(4L), ids(dao.findActiveOfClientByTypeStrictlyBetween(21, "GYM",
                LocalDateTime.of(2026, 11, 9, 10, 0), LocalDateTime.of(2026, 11, 11, 0, 0))));
        assertTrue(dao.findActiveOfClientByTypeStrictlyBetween(22, "GYM",
                LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 11, 30, 0, 0)).isEmpty());
    }

    @Test
    void findOldestPassIdWithUsesDevuelveUnBonoConUsosDelTipo() {
        assertEquals(Optional.of(5L), dao.findOldestPassIdWithUses(22, "GYM"));
        assertEquals(Optional.empty(), dao.findOldestPassIdWithUses(22, "POOL"));
        assertEquals(Optional.empty(), dao.findOldestPassIdWithUses(20, "POOL"));
    }

    @Test
    void countUnusedPassesSumaLosUsosPorTipo() {
        assertEquals(Map.of("GYM", 1), dao.countUnusedPasses(22));
        assertEquals(Map.of(), dao.countUnusedPasses(20));
    }

    @Test
    void insertGastaUnUsoYNoPermiteUsarUnBonoAgotado() {
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);

        long id = dao.insert(5, 5, inicio, 1, 22);

        assertEquals(List.of(id), ids(dao.findActiveByFacilityBetween(5, inicio, inicio.plusHours(1))));
        assertEquals(Optional.empty(), dao.findOldestPassIdWithUses(22, "GYM"));
        assertThrows(IllegalStateException.class, () -> dao.insert(5, 5, inicio.plusDays(2), 1, 22));
    }

    @Test
    void unBonoDeVariosUsosSirveParaVariasReservasYCuentaSusUsos() {
        jdbc.update("UPDATE `pass` SET remaining_uses = 3 WHERE id = 5");
        assertEquals(Map.of("GYM", 3), dao.countUnusedPasses(22));
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);

        dao.insert(5, 5, inicio, 1, 22);
        dao.insert(5, 5, inicio.plusDays(2), 1, 22);

        assertEquals(Map.of("GYM", 1), dao.countUnusedPasses(22));
        assertEquals(Optional.of(5L), dao.findOldestPassIdWithUses(22, "GYM"));
    }

    @Test
    void cancelByCourseDevuelveUnUsoPorCadaReservaDelMismoBono() {
        jdbc.update("UPDATE `pass` SET remaining_uses = 2 WHERE id = 5");
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);
        long primera = dao.insert(5, 5, inicio, 1, 22);
        long segunda = dao.insert(5, 5, inicio.plusDays(2), 1, 22);
        assertEquals(Map.of(), dao.countUnusedPasses(22));

        dao.cancelByCourse(List.of(primera, segunda), 1);

        assertEquals(Map.of("GYM", 2), dao.countUnusedPasses(22));
    }

    @Test
    void cancelByCourseCancelaGuardaElCursoYDevuelveElBono() {
        dao.cancelByCourse(List.of(1L), 1);

        assertTrue(dao.findActiveByFacilityBetween(1, LocalDateTime.of(2026, 11, 10, 0, 0),
                LocalDateTime.of(2026, 11, 11, 0, 0)).isEmpty());
        assertEquals(Optional.of(1L), dao.findOldestPassIdWithUses(20, "POOL"));

        ClientBookingDto cancelada = dao.findByClient(20).stream().filter(b -> b.id() == 1).findFirst().orElseThrow();
        assertEquals(BookingStatus.CANCELLED, cancelada.status());
        assertEquals("Cursillo de natacion", cancelada.cancelledByCourse());
        assertNotNull(cancelada.cancelledAt());

        // El bono devuelto se puede volver a usar
        dao.insert(1, 1, LocalDateTime.of(2026, 11, 20, 10, 0), 1, 20);
    }

    @Test
    void cancelForRepairCancelaLasReservasQueCoincidenYDevuelveElBono() {
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 10, 12, 0);

        assertEquals(1, dao.cancelForRepair(5, inicio, inicio.plusHours(1)));

        assertTrue(dao.findActiveByFacilityBetween(5, inicio, inicio.plusHours(1)).isEmpty());
        assertEquals(Map.of("GYM", 1), dao.countUnusedPasses(21));
        ClientBookingDto cancelada = dao.findByClient(21).stream().filter(b -> b.id() == 4).findFirst().orElseThrow();
        assertEquals(BookingStatus.CANCELLED, cancelada.status());
        assertNull(cancelada.cancelledByCourse());
        assertNotNull(cancelada.cancelledAt());
    }

    @Test
    void cancelForRepairIncluyeLasReservasYaEnCurso() {
        LocalDateTime medioDeLaReserva = LocalDateTime.of(2026, 11, 10, 12, 30);

        assertEquals(1, dao.cancelForRepair(5, medioDeLaReserva, medioDeLaReserva.plusHours(1)));
    }

    @Test
    void cancelForRepairNoTocaLasReservasQueSoloRozanElPeriodo() {
        assertEquals(0, dao.cancelForRepair(5, LocalDateTime.of(2026, 11, 10, 13, 0), LocalDateTime.of(2026, 11, 10, 15, 0)));
        assertEquals(0, dao.cancelForRepair(5, LocalDateTime.of(2026, 11, 10, 10, 0), LocalDateTime.of(2026, 11, 10, 12, 0)));
        assertEquals(Map.of(), dao.countUnusedPasses(21));
    }

    @Test
    void cancelForRepairNoTocaLasReservasDeOtraInstalacion() {
        assertEquals(0, dao.cancelForRepair(1, LocalDateTime.of(2026, 11, 10, 12, 0), LocalDateTime.of(2026, 11, 10, 13, 0)));
        assertEquals(1, dao.findActiveByFacilityBetween(5, LocalDateTime.of(2026, 11, 10, 12, 0),
                LocalDateTime.of(2026, 11, 10, 13, 0)).size());
    }

    @Test
    void findByClientDevuelveLasReservasDeLaMasRecienteALaMasAntigua() {
        assertEquals(List.of(2L, 3L, 1L), dao.findByClient(20).stream().map(ClientBookingDto::id).toList());
        ClientBookingDto padel = dao.findByClient(20).get(1);
        assertEquals("Pistas de Padel", padel.facilityName());
        assertEquals(BookingStatus.ACTIVE, padel.status());
        assertTrue(padel.groupMembers().isEmpty());
    }

    @Test
    void findByClientIncluyeAlRestoDelGrupoYQuienReservo() {
        jdbc.update("INSERT INTO `pass` (id, remaining_uses, price, bought_at, facility_type, client_id, payment_id) VALUES"
                + " (20, 1, 10.00, '2026-11-01 10:00:00', 'PADEL', 20, 1), (21, 1, 10.00, '2026-11-01 10:00:00', 'PADEL', 22, 3)");
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);
        dao.insert(20, 6, inicio, 1, 20);
        long deHugo = dao.insert(21, 6, inicio, 1, 20);

        ClientBookingDto reserva = dao.findByClient(22).stream().filter(b -> b.id() == deHugo).findFirst().orElseThrow();
        assertEquals(List.of("Alberto Suarez Blanco"), reserva.groupMembers());
        assertEquals("Alberto Suarez Blanco", reserva.bookedBy());
        assertNull(dao.findByClient(20).get(0).bookedBy());
    }

    @Test
    void laDuracionSeGuardaYSeLeeConLaReserva() {
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);

        long id = dao.insert(5, 5, inicio, 2, 22);

        ActiveBooking activa = dao.findActiveByFacilityBetween(5, inicio, inicio.plusHours(1)).get(0);
        assertEquals(2, activa.hours());
        assertEquals(inicio.plusHours(2), activa.slot().end());
        assertEquals("Gimnasio Municipal", activa.facilityName());
        ClientBookingDto delSocio = dao.findByClient(22).stream().filter(b -> b.id() == id).findFirst().orElseThrow();
        assertEquals(inicio.plusHours(2), delSocio.end());
    }

    @Test
    void lasReservasDelMismoTipoCuentanAunqueSeanDeOtraInstalacion() {
        jdbc.update("INSERT INTO facility (id, name, type, capacity) VALUES (9, 'Gimnasio Norte', 'GYM', 20)");
        jdbc.update("INSERT INTO `pass` (id, remaining_uses, price, bought_at, facility_type, client_id, payment_id) VALUES"
                + " (30, 1, 10.00, '2026-11-01 10:00:00', 'GYM', 21, 1)");
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 20, 10, 0);
        dao.insert(30, 9, inicio, 1, 21);

        List<ActiveBooking> deGimnasio = dao.findActiveOfClientByTypeStrictlyBetween(21, "GYM",
                inicio.minusHours(1), inicio.plusHours(1));
        assertEquals("Gimnasio Norte", deGimnasio.get(0).facilityName());
        assertTrue(dao.findActiveOfClientByTypeStrictlyBetween(21, "POOL",
                inicio.minusHours(1), inicio.plusHours(1)).isEmpty());
    }

    private static List<Long> ids(List<ActiveBooking> bookings) {
        return bookings.stream().map(ActiveBooking::id).toList();
    }
}
