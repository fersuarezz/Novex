package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;
import giis.ips.service.dashboard.UsageStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;

/** El momento de un uso es el de su reserva ({@code booking.reserved_at}). */
@Repository
@RequiredArgsConstructor
public class JdbcUsageStatsDao implements UsageStatsDao {

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public List<FacilityUsageDto> bookingsByFacility(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        return jdbc.query("SELECT f.id, f.name, COUNT(b.id) AS bookings FROM facility f"
                        + " LEFT JOIN booking b ON b.facility_id = f.id AND b.reserved_at >= ? AND b.reserved_at < ?"
                        + " WHERE 1 = 1" + where.sql()
                        + " GROUP BY f.id, f.name ORDER BY f.name",
                (rs, rowNum) -> new FacilityUsageDto(rs.getLong("id"), rs.getString("name"), rs.getLong("bookings")),
                where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
    }

    @Override
    public long countActiveMembers() {
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM client c JOIN `user` u ON u.id = c.id WHERE u.active = TRUE", Long.class);
        return Objects.requireNonNull(count);
    }
}
