package giis.ips.repository.dashboard;

import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.PassSalesDto;
import giis.ips.domain.model.dashboard.PassUsageDto;
import giis.ips.service.dashboard.PassStatsDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * La fecha de una venta es la de su pago ({@code payment.created_at}); la de un uso, la de su reserva
 * ({@code booking.reserved_at}).
 */
@Repository
@RequiredArgsConstructor
public class JdbcPassStatsDao implements PassStatsDao {

    private final JdbcTemplate jdbc;

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // la subconsulta solo lleva fragmentos fijos; los valores van como argumentos
    public PassSalesDto salesIn(DateRange range, DashboardFilter filter) {
        PaymentShares shares = PaymentShares.of(range, filter);
        String sql = "SELECT COUNT(*) AS purchases, COALESCE(SUM(x.matching), 0) AS passes"
                + " FROM " + shares.sql() + " x WHERE x.matching > 0";
        return jdbc.queryForObject(sql, (rs, rowNum) -> new PassSalesDto(
                rs.getLong("purchases"),
                rs.getLong("passes")), shares.args());
    }

    @Override
    @SuppressWarnings("SqlSourceToSinkFlow") // la subconsulta solo lleva fragmentos fijos; los valores van como argumentos
    public Map<LocalDate, BigDecimal> revenueByDay(DateRange range, DashboardFilter filter) {
        PaymentShares shares = PaymentShares.of(range, filter);
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
        jdbc.query("SELECT DATE(x.created_at) AS day, SUM(" + PaymentShares.REVENUE + ") AS revenue"
                        + " FROM " + shares.sql() + " x WHERE x.matching > 0"
                        + " GROUP BY DATE(x.created_at)",
                rs -> {
                    byDay.put(rs.getObject("day", LocalDate.class), rs.getBigDecimal("revenue"));
                }, shares.args());
        return byDay;
    }

    /**
     * Las reservas activas de una instalación en el rango con lo que vale cada una. Un bono tuvo tantos usos como
     * reservas activas más los que le quedan: cada reserva gasta uno y cancelarla lo devuelve.
     */
    private static final String USES = " FROM booking b JOIN `pass` ps ON ps.id = b.pass_id"
            + " JOIN payment pay ON pay.id = ps.payment_id"
            + " JOIN (SELECT payment_id, SUM(price) AS total_price FROM `pass` GROUP BY payment_id) t ON t.payment_id = pay.id"
            + " JOIN (SELECT pass_id, COUNT(*) AS active_uses FROM booking WHERE status = 'ACTIVE' GROUP BY pass_id) u"
            + "   ON u.pass_id = ps.id"
            + " WHERE b.facility_id = ? AND b.status = 'ACTIVE' AND b.reserved_at >= ? AND b.reserved_at < ?";
    /** Importe pagado por el bono (parte del pago por su precio base) entre todos sus usos. */
    private static final String USE_VALUE = "pay.amount * ps.price / NULLIF(t.total_price, 0) / (ps.remaining_uses + u.active_uses)";

    @Override
    public PassUsageDto usageIn(DateRange range, long facilityId) {
        return jdbc.queryForObject("SELECT COUNT(*) AS uses, COUNT(DISTINCT b.pass_id) AS passes,"
                        + " COALESCE(SUM(" + USE_VALUE + "), 0) AS revenue" + USES,
                (rs, rowNum) -> new PassUsageDto(rs.getLong("uses"), rs.getLong("passes"), rs.getBigDecimal("revenue")),
                facilityId, range.fromDateTime(), range.toExclusiveDateTime());
    }

    @Override
    public Map<LocalDate, BigDecimal> usageRevenueByDay(DateRange range, long facilityId) {
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
        jdbc.query("SELECT DATE(b.reserved_at) AS day, COALESCE(SUM(" + USE_VALUE + "), 0) AS revenue" + USES
                        + " GROUP BY DATE(b.reserved_at)",
                rs -> {
                    byDay.put(rs.getObject("day", LocalDate.class), rs.getBigDecimal("revenue"));
                }, facilityId, range.fromDateTime(), range.toExclusiveDateTime());
        return byDay;
    }

    /**
     * Subconsulta con una fila por pago del rango: su importe, su fecha, la suma de los precios base de sus bonos
     * ({@code total_price}) y la de los que cumplen el filtro ({@code matching_price}). El pago aporta
     * {@code amount * matching_price / total_price}: como los descuentos son porcentajes sobre toda la compra, así
     * cada bono se lleva la parte que pagó de verdad. Sin filtro, {@code matching_price = total_price} y aporta el
     * importe entero. Si todos los bonos son gratis, el pago es de 0 € y no aporta nada.
     */
    private record PaymentShares(String sql, Object[] args) {

        static final String REVENUE = "x.amount * x.matching_price / NULLIF(x.total_price, 0)";

        static PaymentShares of(DateRange range, DashboardFilter filter) {
            boolean byType = filter.facilityType() != null;
            String matching = byType
                    ? "SUM(CASE WHEN ps.facility_type = ? THEN 1 ELSE 0 END) AS matching,"
                    + " SUM(CASE WHEN ps.facility_type = ? THEN ps.price ELSE 0 END) AS matching_price"
                    : "COUNT(*) AS matching, SUM(ps.price) AS matching_price";
            String sql = "(SELECT pay.amount, pay.created_at, SUM(ps.price) AS total_price, " + matching
                    + "  FROM payment pay JOIN `pass` ps ON ps.payment_id = pay.id"
                    + "  WHERE pay.created_at >= ? AND pay.created_at < ?"
                    + "  GROUP BY pay.id, pay.amount, pay.created_at)";
            Object[] args = byType
                    ? new Object[]{filter.facilityType(), filter.facilityType(), range.fromDateTime(), range.toExclusiveDateTime()}
                    : new Object[]{range.fromDateTime(), range.toExclusiveDateTime()};
            return new PaymentShares(sql, args);
        }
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
