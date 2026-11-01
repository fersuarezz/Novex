package giis.ips.repository.booking;

import giis.ips.domain.model.booking.BookingDto;
import giis.ips.service.booking.BookingDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Repository
public class JdbcBookingDao implements BookingDao {

    private static final String SELECT_BOOKINGS = "SELECT id, reserved_at, pass_id, facility_id FROM booking";

    private static final RowMapper<BookingEntity> ENTITY_MAPPER = (rs, rowNum) -> new BookingEntity(
            rs.getLong("id"),
            rs.getObject("reserved_at", LocalDateTime.class),
            rs.getLong("pass_id"),
            rs.getLong("facility_id")
    );

    private final JdbcTemplate jdbc;

    private BookingDto toDto(BookingEntity entity) {
        return new BookingDto(
                entity.id(),
                entity.reservedAt(),
                entity.passId(),
                entity.facilityId()
        );
    }
}
