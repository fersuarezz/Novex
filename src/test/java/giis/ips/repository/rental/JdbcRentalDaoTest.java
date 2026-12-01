package giis.ips.repository.rental;

import giis.ips.domain.model.booking.CancellationPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.booking.ClientBookingDto;
import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.repository.booking.JdbcBookingDao;
import giis.ips.service.booking.BookingDao;
import giis.ips.service.rental.RentalDao;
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
@EnableConfigurationProperties(CancellationPolicy.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcRentalDao.class, JdbcBookingDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/rentals-test-data.sql"})
class JdbcRentalDaoTest {

    private static final LocalDate SABADO_21 = LocalDate.of(2026, 11, 21);
    private static final LocalDate JUEVES_26 = LocalDate.of(2026, 11, 26);
    private static final LocalDate MARTES_1 = LocalDate.of(2026, 12, 1);
    private static final RentalQuoteDto PRESUPUESTO = new RentalQuoteDto(new BigDecimal("480.00"), 2,
            new BigDecimal("3.00"), new BigDecimal("6.00"), new BigDecimal("500.00"));
    private static final long GIMNASIOS_ESTE = 3;

    @Autowired
    private RentalDao dao;

    @Autowired
    private BookingDao bookingDao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void insertGuardaElAlquilerActivoConSusImportesYSinRevisarLaFianza() {
        long id = dao.insert(6, JUEVES_26, GIMNASIOS_ESTE, PRESUPUESTO, 1);

        RentalDto alquiler = dao.findById(id).orElseThrow();
        assertEquals(JUEVES_26, alquiler.date());
        assertEquals("Pistas de Padel", alquiler.facilityName());
        assertEquals("Gimnasios Este", alquiler.companyName());
        assertEquals("este@este.es", alquiler.companyEmail());
        assertEquals("B11111111", alquiler.companyCif());
        assertEquals(new BigDecimal("480.00"), alquiler.price());
        assertEquals(new BigDecimal("6.00"), alquiler.usesCharge());
        assertEquals(new BigDecimal("500.00"), alquiler.deposit());
        assertEquals(RentalStatus.ACTIVE, alquiler.status());
        assertNull(alquiler.depositDeduction());
        assertNull(alquiler.depositResolvedAt());
    }

    @Test
    void noPuedeHaberDosAlquileresActivosElMismoDiaEnLaMismaInstalacion() {
        assertThrows(DataIntegrityViolationException.class, () ->
                dao.insert(6, MARTES_1, GIMNASIOS_ESTE, PRESUPUESTO, 1));
    }

    @Test
    void unAlquilerCanceladoNoOcupaElDia() {
        LocalDate miercoles25 = LocalDate.of(2026, 11, 25);
        assertFalse(dao.existsActiveOn(5, miercoles25));

        dao.insert(5, miercoles25, GIMNASIOS_ESTE, PRESUPUESTO, 1);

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
    void cancelByTicketCancelaLosActivosDeLaInstalacionEntreEsosDias() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 23, 10, 0);

        assertEquals(1, dao.cancelByTicket(6, LocalDate.of(2026, 11, 23), MARTES_1, 2, ahora));

        assertEquals(RentalStatus.ACTIVE, dao.findById(1).orElseThrow().status());
        RentalDto cancelado = dao.findById(2).orElseThrow();
        assertEquals(RentalStatus.CANCELLED, cancelado.status());
        assertEquals(2L, cancelado.cancelTicketId());
        assertEquals(ahora, cancelado.cancelledAt());
        assertFalse(dao.existsActiveOn(6, MARTES_1));
        assertEquals(ahora, refundedAt(3));
        assertNull(refundedAt(2));
    }

    private LocalDateTime refundedAt(long paymentId) {
        return jdbc.queryForObject("SELECT refunded_at FROM payment WHERE id = ?", LocalDateTime.class, paymentId);
    }

    @Test
    void cancelByTicketSoloCancelaLosDiasDelRango() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 23, 10, 0);

        assertEquals(0, dao.cancelByTicket(6, MARTES_1.minusDays(2), MARTES_1.minusDays(1), 2, ahora));
        assertEquals(0, dao.cancelByTicket(6, MARTES_1.plusDays(1), MARTES_1.plusDays(3), 2, ahora));
        assertTrue(dao.existsActiveOn(6, MARTES_1));

        assertEquals(1, dao.cancelByTicket(6, MARTES_1, MARTES_1, 2, ahora));
        assertFalse(dao.existsActiveOn(6, MARTES_1));
    }

    @Test
    void cancelByRentalCancelaLasReservasDevuelveElUsoYCompensaConOtro() {
        bookingDao.cancelByRental(List.of(1L, 2L), 2);

        assertEquals(5, jdbc.queryForObject("SELECT remaining_uses FROM `pass` WHERE id = 1", Integer.class));
        assertEquals(5, jdbc.queryForObject("SELECT remaining_uses FROM `pass` WHERE id = 2", Integer.class));
        ClientBookingDto reserva = bookingDao.findByClient(20).get(0);
        assertEquals(BookingStatus.CANCELLED, reserva.status());
        assertTrue(reserva.cancelledByRental());
        assertFalse(reserva.cancelledByClient());
        assertTrue(reserva.passRefunded());
        assertNull(reserva.cancelledByCourse());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM booking WHERE cancel_rental_id = 2", Integer.class));
    }
}
