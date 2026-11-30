package giis.ips.repository.booking;

import giis.ips.domain.model.booking.CancellationPolicy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.service.booking.BookingDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@EnableConfigurationProperties(CancellationPolicy.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcBookingDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/facility-map-test-data.sql"})
class JdbcBookingDaoBookingsOnTest {

    private static final LocalDate DIA = LocalDate.of(2026, 11, 10);

    @Autowired
    private BookingDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void devuelveLasReservasDelDiaDeTodosLosClientesOrdenadas() {
        assertEquals(List.of(
                new BookingSlotDto(1, 20, LocalDateTime.of(2026, 11, 10, 9, 0), 1, "Alberto Suarez Blanco"),
                new BookingSlotDto(5, 21, LocalDateTime.of(2026, 11, 10, 12, 0), 1, "Beatriz Leon Mora"),
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 23, 59, 59), 1, "Beatriz Leon Mora")
        ), dao.getBookingsOn(DIA));
    }

    @Test
    void elDiaIncluyeLas235959YExcluyeLas0000DelDiaSiguiente() {
        List<LocalDateTime> horas = dao.getBookingsOn(DIA).stream().map(BookingSlotDto::reservedAt).toList();

        assertTrue(horas.contains(LocalDateTime.of(2026, 11, 10, 23, 59, 59)));
        assertFalse(horas.contains(LocalDateTime.of(2026, 11, 11, 0, 0)));
        assertFalse(horas.contains(LocalDateTime.of(2026, 11, 9, 10, 0)));
    }

    @Test
    void noDevuelveLasReservasDeOtrosDiasAunqueSeanDelMismoCliente() {
        // Alberto (20) también tiene reservas los días 11 y 12
        assertTrue(dao.getBookingsOn(DIA).stream()
                .allMatch(r -> r.reservedAt().toLocalDate().equals(DIA)));
    }

    @Test
    void diaSinReservasDevuelveVacio() {
        assertTrue(dao.getBookingsOn(LocalDate.of(2026, 12, 15)).isEmpty());
    }

    @Test
    void noDevuelveLasReservasCanceladas() {
        jdbc.update("UPDATE booking SET status = 'CANCELLED', cancelled_at = CURRENT_TIMESTAMP"
                + " WHERE facility_id = 1 AND reserved_at = '2026-11-10 09:00:00'");

        assertTrue(dao.getBookingsOn(DIA).stream().noneMatch(r -> r.facilityId() == 1));
    }
}
