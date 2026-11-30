package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.RentalDepositDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.service.dashboard.RentalStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Repository
@RequiredArgsConstructor
public class JdbcRentalStatsDao implements RentalStatsDao {

    private static final String FROM = " FROM facility_rental r JOIN facility f ON f.id = r.facility_id";
    private static final String CREATED_IN = " WHERE r.created_at >= ? AND r.created_at < ?";

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public Map<LocalDate, BigDecimal> incomeByDay(DateRange range, DashboardFilter filter, LocalDate today) {
        SqlFilter where = onFacility(filter);
        return sumByDay("SELECT r.rental_date AS day, SUM(r.price + r.uses_charge) AS amount" + FROM
                        + " WHERE r.status = '" + RentalStatus.ACTIVE + "' AND r.rental_date BETWEEN ? AND ?"
                        + " AND r.rental_date < ?" + where.sql() + " GROUP BY r.rental_date",
                where.argsAfter(range.from(), range.to(), today));
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow")
    public Map<LocalDate, BigDecimal> depositDeductionsByDay(DateRange range, DashboardFilter filter) {
        SqlFilter where = onFacility(filter);
        return sumByDay("SELECT DATE(r.deposit_resolved_at) AS day, SUM(r.deposit_deduction) AS amount" + FROM
                        + " WHERE r.deposit_deduction > 0 AND r.deposit_resolved_at >= ? AND r.deposit_resolved_at < ?"
                        + where.sql() + " GROUP BY DATE(r.deposit_resolved_at)",
                where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
    }

    private Map<LocalDate, BigDecimal> sumByDay(String sql, Object[] args) {
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
        jdbc.query(sql, rs -> {
            byDay.put(rs.getObject("day", LocalDate.class), rs.getBigDecimal("amount"));
        }, args);
        return byDay;
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow")
    public List<RentalDepositDto> depositsIn(DateRange range, DashboardFilter filter) {
        SqlFilter where = onFacility(filter);
        return jdbc.query("SELECT r.rental_date, r.status, r.deposit, r.deposit_deduction" + FROM + CREATED_IN
                        + where.sql(),
                (rs, rowNum) -> new RentalDepositDto(
                        rs.getObject("rental_date", LocalDate.class),
                        RentalStatus.valueOf(rs.getString("status")),
                        rs.getBigDecimal("deposit"),
                        rs.getBigDecimal("deposit_deduction")),
                where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
    }

    private static SqlFilter onFacility(DashboardFilter filter) {
        return SqlFilter.onFacility(filter, "f.id", "f.type");
    }
}
