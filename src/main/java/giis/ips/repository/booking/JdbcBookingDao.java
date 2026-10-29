package giis.ips.repository.booking;

import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.service.booking.BookingDao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class JdbcBookingDao implements BookingDao {

    private static final String SQL_FIND_BOOKINGS_ON_OR_OF = """
        SELECT b.facility_id, p.client_id, b.reserved_at
        FROM booking b JOIN `pass` p ON p.id = b.pass_id
        WHERE (b.reserved_at >= ? AND b.reserved_at < ?)
           OR p.client_id = ?
        ORDER BY b.reserved_at, b.id
        """;

    private static final RowMapper<BookingSlotDto> BOOKING_SLOT_MAPPER = (rs, rowNum) -> new BookingSlotDto(
            rs.getLong("facility_id"),
            rs.getLong("client_id"),
            rs.getObject("reserved_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;

    public JdbcBookingDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<BookingSlotDto> getBookingsOnOrOf(LocalDate day, long clientId) {
        return jdbc.query(SQL_FIND_BOOKINGS_ON_OR_OF, BOOKING_SLOT_MAPPER,
                day.atStartOfDay(), day.plusDays(1).atStartOfDay(), clientId);
    }
}
