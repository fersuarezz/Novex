package giis.ips.repository.booking;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.service.booking.BookingDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcBookingDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/facility-map-test-data.sql"})
class JdbcBookingDaoTest {

    private static final LocalDate DIA = LocalDate.of(2026, 11, 10);

    @Autowired
    private BookingDao dao;

    @Test
    void devuelveLasReservasDelDiaDeTodosYTodasLasDelClienteOrdenadas() {
        assertEquals(List.of(
                new BookingSlotDto(1, 20, LocalDateTime.of(2026, 11, 10, 9, 0)),
                new BookingSlotDto(5, 21, LocalDateTime.of(2026, 11, 10, 12, 0)),
                new BookingSlotDto(6, 21, LocalDateTime.of(2026, 11, 10, 23, 59, 59)),
                new BookingSlotDto(6, 20, LocalDateTime.of(2026, 11, 11, 18, 0)),
                new BookingSlotDto(1, 20, LocalDateTime.of(2026, 11, 12, 9, 0))
        ), dao.getBookingsOnOrOf(DIA, 20));
    }

    @Test
    void lasReservasDeOtrosSoloSalenSiSonDeEseDia() {
        // El cliente 22 no tiene reservas: solo salen las de los demás en ese día
        List<BookingSlotDto> reservas = dao.getBookingsOnOrOf(DIA, 22);

        assertEquals(3, reservas.size());
        assertTrue(reservas.stream().allMatch(r -> r.reservedAt().toLocalDate().equals(DIA)));
    }

    @Test
    void elDiaIncluyeLas235959YExcluyeLas0000DelDiaSiguiente() {
        List<LocalDateTime> horas = dao.getBookingsOnOrOf(DIA, 22).stream().map(BookingSlotDto::reservedAt).toList();

        assertTrue(horas.contains(LocalDateTime.of(2026, 11, 10, 23, 59, 59)));
        assertFalse(horas.contains(LocalDateTime.of(2026, 11, 11, 0, 0)));
        assertFalse(horas.contains(LocalDateTime.of(2026, 11, 9, 10, 0)));
    }

    @Test
    void lasReservasDelClienteSalenDeCualquierFechaYSoloUnaVez() {
        List<BookingSlotDto> deBeatriz = dao.getBookingsOnOrOf(DIA, 21).stream()
                .filter(r -> r.clientId() == 21)
                .toList();

        // Las de los días 9 y 11 salen por ser suyas; la de las 12:00 del día 10 cumple las dos condiciones
        assertEquals(4, deBeatriz.size());
        assertEquals(1, deBeatriz.stream().filter(r -> r.reservedAt().equals(LocalDateTime.of(2026, 11, 10, 12, 0))).count());
    }

    @Test
    void diaSinReservasYClienteSinReservasDevuelveVacio() {
        assertTrue(dao.getBookingsOnOrOf(LocalDate.of(2026, 12, 15), 22).isEmpty());
    }
}
