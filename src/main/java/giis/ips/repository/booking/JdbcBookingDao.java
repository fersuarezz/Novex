package giis.ips.repository.booking;

import giis.ips.domain.model.booking.BookingDto;
import giis.ips.domain.model.booking.BookingSlotDto;
import giis.ips.service.booking.BookingDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Repository
public class JdbcBookingDao implements BookingDao {

    private static final String SELECT_BOOKINGS = "SELECT id, reserved_at, pass_id, facility_id FROM booking";

    private static final String SQL_FIND_BOOKINGS_ON = """
        SELECT b.facility_id, p.client_id, b.reserved_at
        FROM booking b JOIN `pass` p ON p.id = b.pass_id
        WHERE b.reserved_at >= ? AND b.reserved_at < ?
        ORDER BY b.reserved_at, b.id
        """;

    private static final RowMapper<BookingEntity> ENTITY_MAPPER = (rs, rowNum) -> new BookingEntity(
            rs.getLong("id"),
            rs.getObject("reserved_at", LocalDateTime.class),
            rs.getLong("pass_id"),
            rs.getLong("facility_id")
    );

    private static final RowMapper<BookingSlotDto> BOOKING_SLOT_MAPPER = (rs, rowNum) -> new BookingSlotDto(
            rs.getLong("facility_id"),
            rs.getLong("client_id"),
            rs.getObject("reserved_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public List<BookingSlotDto> getBookingsOn(LocalDate day) {
        return jdbc.query(SQL_FIND_BOOKINGS_ON, BOOKING_SLOT_MAPPER,
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    private BookingDto toDto(BookingEntity entity) {
        return new BookingDto(
                entity.id(),
                entity.reservedAt(),
                entity.passId(),
                entity.facilityId()
        );
    }
}
