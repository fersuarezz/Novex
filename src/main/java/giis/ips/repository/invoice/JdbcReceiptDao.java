package giis.ips.repository.invoice;

import giis.ips.domain.model.invoice.Receipt;
import giis.ips.domain.model.invoice.ReceiptBatch;
import giis.ips.domain.model.invoice.ReceiptStatus;
import giis.ips.service.invoice.ReceiptDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class JdbcReceiptDao implements ReceiptDao {

    private static final String INSERT_RECEIPT =
            "INSERT INTO receipt (client_id, status) VALUES (?, '" + ReceiptStatus.GENERATED + "')";
    private static final String SELECT_RECEIPTS_BY_IDS =
            "SELECT id, client_id, receipt_batch_id, status, return_reason FROM receipt WHERE id IN (:ids) ORDER BY id";
    private static final String SELECT_IDS_BY_STATUS = "SELECT id FROM receipt WHERE status = ? ORDER BY id";
    private static final String SELECT_IDS_BY_BATCH = "SELECT id FROM receipt WHERE receipt_batch_id = ? ORDER BY id";
    private static final String ASSIGN_BATCH =
            "UPDATE receipt SET receipt_batch_id = :batchId, status = '" + ReceiptStatus.ISSUED + "'"
                    + " WHERE id IN (:ids) AND receipt_batch_id IS NULL AND status = '" + ReceiptStatus.GENERATED + "'";

    private static final String INSERT_BATCH = "INSERT INTO receipt_batch (bank_code) VALUES (?)";
    private static final String SELECT_BATCHES = "SELECT id, bank_code, created_at FROM receipt_batch ORDER BY id DESC";

    private static final RowMapper<Receipt> MAPPER = (rs, rowNum) -> new Receipt(
            rs.getLong("id"),
            rs.getLong("client_id"),
            rs.getObject("receipt_batch_id", Long.class),
            ReceiptStatus.valueOf(rs.getString("status")),
            rs.getString("return_reason")
    );

    private static final RowMapper<ReceiptBatch> BATCH_MAPPER = (rs, rowNum) -> new ReceiptBatch(
            rs.getLong("id"),
            rs.getString("bank_code"),
            rs.getObject("created_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    @Override
    public long insert(long clientId) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_RECEIPT, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, clientId);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public List<Receipt> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return namedJdbc.query(SELECT_RECEIPTS_BY_IDS, Map.of("ids", ids), MAPPER);
    }

    @Override
    public List<Long> findIdsByStatus(ReceiptStatus status) {
        return jdbc.queryForList(SELECT_IDS_BY_STATUS, Long.class, status.name());
    }

    @Override
    public List<Long> findIdsByBatch(long batchId) {
        return jdbc.queryForList(SELECT_IDS_BY_BATCH, Long.class, batchId);
    }

    @Override
    public long insertBatch(String bankCode) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_BATCH, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, bankCode);
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public List<ReceiptBatch> findBatches() {
        return jdbc.query(SELECT_BATCHES, BATCH_MAPPER);
    }

    @Override
    public int assignBatch(Collection<Long> receiptIds, long batchId) {
        if (receiptIds.isEmpty()) {
            return 0;
        }
        return namedJdbc.update(ASSIGN_BATCH, Map.of("batchId", batchId, "ids", receiptIds));
    }
}
