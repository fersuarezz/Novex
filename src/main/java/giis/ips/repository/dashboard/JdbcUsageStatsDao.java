package giis.ips.repository.dashboard;

import giis.ips.domain.model.booking.BookingStatus;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.service.dashboard.UsageStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

/**
 * Cada fila de {@code booking} es un uso: en las reservas en grupo hay una por socio. Su momento es el inicio de la
 * franja reservada ({@code booking.reserved_at}).
 */
@Repository
@RequiredArgsConstructor
public class JdbcUsageStatsDao implements UsageStatsDao {

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public List<FacilityUsageDto> bookingsByFacility(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        return jdbc.query("SELECT f.id, f.name, COUNT(b.id) AS bookings FROM facility f"
                        + " JOIN facility_type ft ON ft.name = f.type"
                        + " LEFT JOIN booking b ON b.facility_id = f.id AND b.status = '" + BookingStatus.ACTIVE.name() + "'"
                        + " AND b.reserved_at >= ? AND b.reserved_at < ?"
                        + " WHERE ft.book_type <> '" + BookType.NONE.name() + "'" + where.sql()
                        + " GROUP BY f.id, f.name ORDER BY f.name",
                (rs, rowNum) -> new FacilityUsageDto(rs.getLong("id"), rs.getString("name"), rs.getLong("bookings")),
                where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
    }

    @Override
    public long countActiveMembers() {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM client c JOIN `user` u ON u.id = c.id WHERE u.active = TRUE AND c.deleted_at IS NULL", Long.class);
        return Objects.requireNonNull(count);
    }
}
