package giis.ips.repository.rental;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.rental.NewRentalDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.domain.model.ticket.TicketType;
import giis.ips.repository.booking.JdbcBookingDao;
import giis.ips.repository.ticket.JdbcTicketDao;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.rental.RentalDao;
import giis.ips.service.ticket.TicketDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcRentalDao.class, JdbcBookingDao.class, JdbcTicketDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/rentals-test-data.sql"})
class JdbcRentalDaoTest {

    private static final LocalDate SABADO_21 = LocalDate.of(2026, 11, 21);
    private static final LocalDate JUEVES_26 = LocalDate.of(2026, 11, 26);
    private static final LocalDate MARTES_1 = LocalDate.of(2026, 12, 1);
    private static final RentalQuoteDto PRESUPUESTO = new RentalQuoteDto(new BigDecimal("480.00"), 2,
            new BigDecimal("2.00"), new BigDecimal("4.00"), new BigDecimal("500.00"));

    @Autowired
    private RentalDao dao;

    @Autowired
    private BookingDao bookingDao;

    @Autowired
    private TicketDao ticketDao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void insertGuardaElAlquilerActivoConSusImportesYSinRevisarLaFianza() {
        long id = dao.insert(new NewRentalDto(6, JUEVES_26, "Club Oeste", "oeste@oeste.es", "G22222222"), PRESUPUESTO, 1);

        RentalDto alquiler = dao.findById(id).orElseThrow();
        assertEquals(JUEVES_26, alquiler.date());
        assertEquals("Pistas de Padel", alquiler.facilityName());
        assertEquals("Club Oeste", alquiler.companyName());
        assertEquals("oeste@oeste.es", alquiler.companyEmail());
        assertEquals("G22222222", alquiler.companyCif());
        assertEquals(new BigDecimal("480.00"), alquiler.price());
        assertEquals(new BigDecimal("4.00"), alquiler.compensation());
        assertEquals(new BigDecimal("500.00"), alquiler.deposit());
        assertEquals(RentalStatus.ACTIVE, alquiler.status());
        assertNull(alquiler.depositDeduction());
        assertNull(alquiler.depositResolvedAt());
    }

    @Test
    void noPuedeHaberDosAlquileresActivosElMismoDiaEnLaMismaInstalacion() {
        assertThrows(DataIntegrityViolationException.class, () ->
                dao.insert(new NewRentalDto(6, MARTES_1, "Club Oeste", "oeste@oeste.es", "G22222222"), PRESUPUESTO, 1));
    }

    @Test
    void unAlquilerCanceladoNoOcupaElDia() {
        LocalDate miercoles25 = LocalDate.of(2026, 11, 25);
        assertFalse(dao.existsActiveOn(5, miercoles25));

        dao.insert(new NewRentalDto(5, miercoles25, "Club Oeste", "oeste@oeste.es", "G22222222"), PRESUPUESTO, 1);

        assertTrue(dao.existsActiveOn(5, miercoles25));
    }

    @Test
    void findActiveDatesBetweenDaLosDiasAlquiladosDelRango() {
        assertEquals(List.of(SABADO_21, MARTES_1), dao.findActiveDatesBetween(6, SABADO_21, MARTES_1));
        assertEquals(List.of(SABADO_21), dao.findActiveDatesBetween(6, SABADO_21, SABADO_21));
        assertEquals(List.of(), dao.findActiveDatesBetween(6, JUEVES_26, JUEVES_26));
        assertEquals(List.of(), dao.findActiveDatesBetween(5, SABADO_21, MARTES_1));
    }

    @Test
    void findAllDaTodosDelDiaMasLejanoAlMasAntiguo() {
        List<RentalDto> alquileres = dao.findAll();

        assertEquals(List.of(2L, 3L, 1L), alquileres.stream().map(RentalDto::id).toList());
        RentalDto cancelado = alquileres.get(1);
        assertEquals(RentalStatus.CANCELLED, cancelado.status());
        assertEquals(1L, cancelado.cancelTicketId());
        assertEquals(LocalDateTime.of(2026, 11, 22, 9, 0), cancelado.cancelledAt());
    }

    @Test
    void laFianzaSoloSeRevisaUnaVezYEnAlquileresActivos() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 23, 10, 0);

        assertTrue(dao.resolveDeposit(1, new BigDecimal("120.50"), ahora));
        assertFalse(dao.resolveDeposit(1, BigDecimal.ZERO, ahora));
        assertFalse(dao.resolveDeposit(3, BigDecimal.ZERO, ahora));

        RentalDto revisado = dao.findById(1).orElseThrow();
        assertEquals(new BigDecimal("120.50"), revisado.depositDeduction());
        assertEquals(ahora, revisado.depositResolvedAt());
        assertEquals(new BigDecimal("379.50"), revisado.depositReturned());
    }

    @Test
    void noSeDescuentaMasQueLaFianza() {
        assertThrows(DataIntegrityViolationException.class,
                () -> dao.resolveDeposit(1, new BigDecimal("500.01"), LocalDateTime.of(2026, 11, 23, 10, 0)));
    }

    @Test
    void cancelByTicketCancelaLosActivosDeLaInstalacionDesdeEseDia() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 23, 10, 0);

        // El del sábado 21 ya pasó: solo se cancela el del martes 1
        assertEquals(1, dao.cancelByTicket(6, LocalDate.of(2026, 11, 23), 2, ahora));

        assertEquals(RentalStatus.ACTIVE, dao.findById(1).orElseThrow().status());
        RentalDto cancelado = dao.findById(2).orElseThrow();
        assertEquals(RentalStatus.CANCELLED, cancelado.status());
        assertEquals(2L, cancelado.cancelTicketId());
        assertEquals(ahora, cancelado.cancelledAt());
        assertFalse(dao.existsActiveOn(6, MARTES_1));
    }

    @Test
    void cancelByRentalCancelaLasReservasSinDevolverElUso() {
        bookingDao.cancelByRental(List.of(1L, 2L), 2);

        assertEquals(3, jdbc.queryForObject("SELECT remaining_uses FROM `pass` WHERE id = 1", Integer.class));
        ClientBookingDto reserva = bookingDao.findByClient(20).get(0);
        assertEquals(BookingStatus.CANCELLED, reserva.status());
        assertTrue(reserva.cancelledByRental());
        assertFalse(reserva.cancelledByClient());
        assertFalse(reserva.passRefunded());
        assertNull(reserva.cancelledByCourse());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM booking WHERE cancel_rental_id = 2", Integer.class));
    }

    @Test
    void hasOpenSoloCuentaLasDelTipoSinCerrar() {
        assertTrue(ticketDao.hasOpen(TicketType.MAINTENANCE, 5));
        assertFalse(ticketDao.hasOpen(TicketType.MAINTENANCE, 6));
        assertTrue(ticketDao.hasOpen(TicketType.INCIDENT, 6));
    }
}
