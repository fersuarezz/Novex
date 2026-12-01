package giis.ips.repository.rental;

import giis.ips.domain.model.rental.RentalDto;
import giis.ips.domain.model.rental.RentalQuoteDto;
import giis.ips.domain.model.rental.RentalStatus;
import giis.ips.service.rental.RentalDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcRentalDao implements RentalDao {

    private static final String ACTIVE = " r.status = '" + RentalStatus.ACTIVE + "'";

    private static final String SELECT_RENTALS =
            "SELECT r.id, r.rental_date, r.facility_id, f.name AS facility_name, c.name AS company_name,"
                    + " c.email AS company_email, c.cif AS company_cif, r.price, r.uses_charge, r.deposit,"
                    + " r.deposit_deduction, r.deposit_resolved_at, r.status, r.cancelled_at, r.cancel_ticket_id,"
                    + " r.created_at"
                    + " FROM facility_rental r JOIN facility f ON f.id = r.facility_id"
                    + " JOIN company c ON c.id = r.company_id";

    private static final String INSERT_RENTAL =
            "INSERT INTO facility_rental (rental_date, facility_id, company_id, price, uses_charge, deposit,"
                    + " payment_id) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";

    private static final String RESOLVE_DEPOSIT =
            "UPDATE facility_rental r SET r.deposit_deduction = ?, r.deposit_resolved_at = ?"
                    + " WHERE r.id = ? AND r.deposit_deduction IS NULL AND" + ACTIVE;

    private static final String CANCEL_BY_TICKET =
            "UPDATE facility_rental r SET r.status = '" + RentalStatus.CANCELLED + "', r.cancelled_at = ?,"
                    + " r.cancel_ticket_id = ? WHERE r.facility_id = ? AND r.rental_date BETWEEN ? AND ? AND" + ACTIVE;

    private static final String REFUND_PAYMENTS =
            "UPDATE payment p JOIN facility_rental r ON r.payment_id = p.id SET p.refunded_at = ?"
                    + " WHERE r.facility_id = ? AND r.rental_date BETWEEN ? AND ? AND" + ACTIVE;

    private static final RowMapper<RentalEntity> ENTITY_MAPPER = (rs, rowNum) -> new RentalEntity(
            rs.getLong("id"),
            rs.getObject("rental_date", LocalDate.class),
            rs.getLong("facility_id"),
            rs.getString("facility_name"),
            rs.getString("company_name"),
            rs.getString("company_email"),
            rs.getString("company_cif"),
            rs.getBigDecimal("price"),
            rs.getBigDecimal("uses_charge"),
            rs.getBigDecimal("deposit"),
            rs.getBigDecimal("deposit_deduction"),
            rs.getObject("deposit_resolved_at", LocalDateTime.class),
            rs.getString("status"),
            rs.getObject("cancelled_at", LocalDateTime.class),
            rs.getObject("cancel_ticket_id", Long.class),
            rs.getObject("created_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public long insert(long facilityId, LocalDate date, long companyId, RentalQuoteDto quote, long paymentId) {
        Long id = jdbc.queryForObject(INSERT_RENTAL, Long.class, date, facilityId, companyId,
                quote.price(), quote.usesCharge(), quote.deposit(), paymentId);
        return Objects.requireNonNull(id, "INSERT into facility_rental returned a null id");
    }

    @Override
    public boolean existsActiveOn(long facilityId, LocalDate date) {
        return !findActiveDatesBetween(facilityId, date, date).isEmpty();
    }

    @Override
    public List<LocalDate> findActiveDatesBetween(long facilityId, LocalDate from, LocalDate to) {
        return jdbc.query("SELECT r.rental_date FROM facility_rental r WHERE r.facility_id = ? AND" + ACTIVE
                        + " AND r.rental_date BETWEEN ? AND ? ORDER BY r.rental_date",
                (rs, rowNum) -> rs.getObject("rental_date", LocalDate.class), facilityId, from, to);
    }

    @Override
    public List<RentalDto> findAll() {
        return jdbc.query(SELECT_RENTALS + " ORDER BY r.rental_date DESC, r.id DESC", ENTITY_MAPPER)
                .stream()
                .map(RentalEntity::toDto)
                .toList();
    }

    @Override
    public Optional<RentalDto> findById(long id) {
        return jdbc.query(SELECT_RENTALS + " WHERE r.id = ?", ENTITY_MAPPER, id)
                .stream()
                .map(RentalEntity::toDto)
                .findFirst();
    }

    @Override
    public boolean resolveDeposit(long id, BigDecimal deduction, LocalDateTime resolvedAt) {
        return jdbc.update(RESOLVE_DEPOSIT, deduction, resolvedAt, id) == 1;
    }

    @Override
    public List<RentalDto> findActiveBetween(long facilityId, LocalDate from, LocalDate to) {
        return jdbc.query(SELECT_RENTALS + " WHERE r.facility_id = ? AND r.rental_date BETWEEN ? AND ? AND" + ACTIVE
                        + " ORDER BY r.rental_date, r.id", ENTITY_MAPPER, facilityId, from, to)
                .stream()
                .map(RentalEntity::toDto)
                .toList();
    }

    @Override
    public int cancelByTicket(long facilityId, LocalDate from, LocalDate to, long ticketId, LocalDateTime cancelledAt) {
        jdbc.update(REFUND_PAYMENTS, cancelledAt, facilityId, from, to);
        return jdbc.update(CANCEL_BY_TICKET, cancelledAt, ticketId, facilityId, from, to);
    }
}
