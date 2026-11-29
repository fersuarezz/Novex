package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.service.dashboard.RentalStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Repository
@RequiredArgsConstructor
public class JdbcRentalStatsDao implements RentalStatsDao {

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public Map<LocalDate, BigDecimal> revenueByDay(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacility(filter, "f.id", "f.type");
        String from = " FROM facility_rental r JOIN facility f ON f.id = r.facility_id";
        String sql = "SELECT day, SUM(amount) AS revenue FROM ("
                + " SELECT DATE(r.created_at) AS day, r.price + r.uses_charge AS amount" + from
                + " WHERE r.status <> 'CANCELLED' AND r.created_at >= ? AND r.created_at < ?" + where.sql()
                + " UNION ALL"
                + " SELECT DATE(r.deposit_resolved_at) AS day, r.deposit_deduction AS amount" + from
                + " WHERE r.deposit_deduction > 0 AND r.deposit_resolved_at >= ? AND r.deposit_resolved_at < ?"
                + where.sql()
                + ") x GROUP BY day";
        List<Object> args = new ArrayList<>(List.of(where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime())));
        args.addAll(List.of(where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime())));

        Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
        jdbc.query(sql, rs -> {
            byDay.put(rs.getObject("day", LocalDate.class), rs.getBigDecimal("revenue"));
        }, args.toArray());
        return byDay;
    }
}
