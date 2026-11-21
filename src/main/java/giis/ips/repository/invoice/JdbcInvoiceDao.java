package giis.ips.repository.invoice;

import giis.ips.domain.model.invoice.InvoiceDto;
import giis.ips.domain.model.invoice.NewInvoiceDto;
import giis.ips.repository.ActiveDays;
import giis.ips.service.invoice.InvoiceDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class JdbcInvoiceDao implements InvoiceDao {

    private static final String SELECT_INVOICES =
            "SELECT id, issue_date, value_date, period, concept, amount, activeDays, client_id, event_id,"
                    + " receipt_id, rejected_intake_id FROM invoice";
    private static final String ORDER_BY_ISSUE_DATE = " ORDER BY issue_date, period, id";

    private static final String INSERT_INVOICE =
            "INSERT INTO invoice (issue_date, value_date, period, concept, amount, activeDays, client_id, event_id,"
                    + " receipt_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String COPY_TO_RECEIPT =
            "INSERT INTO invoice (issue_date, value_date, period, concept, amount, activeDays, client_id, event_id,"
                    + " receipt_id, attempt)"
                    + " SELECT ?, value_date, period, concept, amount, activeDays, client_id, event_id, ?, attempt + 1"
                    + " FROM invoice WHERE receipt_id = ? ORDER BY id";
    private static final String MARK_REJECTED =
            "UPDATE invoice SET rejected_intake_id = :intakeId WHERE receipt_id IN (:receiptIds)";

    private static final RowMapper<InvoiceDto> MAPPER = (rs, rowNum) -> new InvoiceDto(
            rs.getLong("id"),
            rs.getObject("issue_date", LocalDate.class),
            rs.getObject("value_date", LocalDate.class),
            YearMonth.from(rs.getObject("period", LocalDate.class)),
            rs.getString("concept"),
            rs.getBigDecimal("amount"),
            ActiveDays.toDays(rs.getInt("activeDays")),
            rs.getLong("client_id"),
            rs.getLong("event_id"),
            rs.getLong("receipt_id"),
            rs.getObject("rejected_intake_id", Long.class)
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public long insert(long receiptId, NewInvoiceDto invoice) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_INVOICE, Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, invoice.issueDate());
            ps.setObject(2, invoice.valueDate());
            ps.setObject(3, invoice.period().atDay(1));
            ps.setString(4, invoice.concept());
            ps.setBigDecimal(5, invoice.amount());
            ps.setInt(6, ActiveDays.toMask(invoice.activeDays()));
            ps.setLong(7, invoice.clientId());
            ps.setLong(8, invoice.eventId());
            ps.setLong(9, receiptId);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public List<InvoiceDto> findByClient(long clientId) {
        return jdbc.query(SELECT_INVOICES + " WHERE client_id = ?" + ORDER_BY_ISSUE_DATE, MAPPER, clientId);
    }

    @Override
    public List<InvoiceDto> findByIssueMonth(YearMonth month) {
        return jdbc.query(SELECT_INVOICES + " WHERE issue_date BETWEEN ? AND ?" + ORDER_BY_ISSUE_DATE,
                MAPPER, month.atDay(1), month.atEndOfMonth());
    }

    @Override
    public List<InvoiceDto> findByReceipts(Collection<Long> receiptIds) {
        if (receiptIds.isEmpty()) {
            return List.of();
        }
        return namedJdbc.query(SELECT_INVOICES + " WHERE receipt_id IN (:receiptIds)" + ORDER_BY_ISSUE_DATE,
                Map.of("receiptIds", receiptIds), MAPPER);
    }

    @Override
    public int copyToReceipt(long fromReceiptId, long toReceiptId, LocalDate issueDate) {
        return jdbc.update(COPY_TO_RECEIPT, issueDate, toReceiptId, fromReceiptId);
    }

    @Override
    public int markRejected(Collection<Long> receiptIds, long intakeId) {
        if (receiptIds.isEmpty()) {
            return 0;
        }
        return namedJdbc.update(MARK_REJECTED, Map.of("intakeId", intakeId, "receiptIds", receiptIds));
    }
}
