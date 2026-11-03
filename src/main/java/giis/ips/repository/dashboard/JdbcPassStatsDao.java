package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.service.dashboard.PassStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/** La fecha de una venta es la de su pago ({@code payment.created_at}). */
@Repository
@RequiredArgsConstructor
public class JdbcPassStatsDao implements PassStatsDao {

    private final JdbcTemplate jdbc;

    /**
     * Por cada pago se suman los precios base de sus bonos ({@code total_price}) y los de los bonos que cumplen el
     * filtro ({@code matching_price}); el pago aporta {@code amount * matching_price / total_price}. Como los
     * descuentos son porcentajes sobre toda la compra, así cada bono se lleva la parte que pagó de verdad. Sin
     * filtro, {@code matching_price = total_price} y aporta el importe entero. Si todos los bonos son gratis, el pago
     * es de 0 € y no aporta nada.
     */
    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // "matching" es una de dos expresiones fijas; los valores van como argumentos
    public PassSalesDto salesIn(DateRange range, DashboardFilter filter) {
        boolean byType = filter.facilityType() != null;
        String matching = byType
                ? "SUM(CASE WHEN ps.facility_type = ? THEN 1 ELSE 0 END) AS matching,"
                + " SUM(CASE WHEN ps.facility_type = ? THEN ps.price ELSE 0 END) AS matching_price"
                : "COUNT(*) AS matching, SUM(ps.price) AS matching_price";
        String sql = "SELECT COUNT(*) AS purchases, COALESCE(SUM(x.matching), 0) AS passes,"
                + " COALESCE(SUM(x.amount * x.matching_price / NULLIF(x.total_price, 0)), 0) AS revenue"
                + " FROM (SELECT pay.amount, SUM(ps.price) AS total_price, " + matching
                + "       FROM payment pay JOIN `pass` ps ON ps.payment_id = pay.id"
                + "       WHERE pay.created_at >= ? AND pay.created_at < ?"
                + "       GROUP BY pay.id, pay.amount) x"
                + " WHERE x.matching > 0";
        Object[] args = byType
                ? new Object[]{filter.facilityType(), filter.facilityType(), range.fromDateTime(), range.toExclusiveDateTime()}
                : new Object[]{range.fromDateTime(), range.toExclusiveDateTime()};
        return jdbc.queryForObject(sql, (rs, rowNum) -> new PassSalesDto(
                rs.getLong("purchases"),
                rs.getLong("passes"),
                rs.getBigDecimal("revenue").setScale(2, RoundingMode.HALF_UP)), args);
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // where.sql() solo contiene fragmentos fijos con "?"; los valores van como argumentos
    public Map<String, Long> passesByFacilityType(DateRange range, DashboardFilter filter) {
        SqlFilter where = SqlFilter.onFacilityType(filter, "ft.name");
        Map<String, Long> passesByType = new LinkedHashMap<>();
        jdbc.query("SELECT ft.name, COALESCE(sold.total, 0) AS total FROM facility_type ft"
                        + " LEFT JOIN (SELECT ps.facility_type, COUNT(*) AS total"
                        + "            FROM `pass` ps JOIN payment pay ON pay.id = ps.payment_id"
                        + "            WHERE pay.created_at >= ? AND pay.created_at < ?"
                        + "            GROUP BY ps.facility_type) sold ON sold.facility_type = ft.name"
                        + " WHERE 1 = 1" + where.sql() + " ORDER BY ft.name",
                rs -> {
                    passesByType.put(rs.getString("name"), rs.getLong("total"));
                }, where.argsAfter(range.fromDateTime(), range.toExclusiveDateTime()));
        return passesByType;
    }
}
