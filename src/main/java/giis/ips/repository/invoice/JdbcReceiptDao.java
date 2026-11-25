package giis.ips.repository.invoice;

import giis.ips.domain.model.invoice.Intake;
import giis.ips.domain.model.invoice.IntakeFile;
import giis.ips.domain.model.invoice.PayerDto;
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

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcReceiptDao implements ReceiptDao {

    private static final String INSERT_RECEIPT =
            "INSERT INTO receipt (client_id, status) VALUES (?, '" + ReceiptStatus.GENERATED + "')";
    private static final String INSERT_REISSUE =
            "INSERT INTO receipt (client_id, status, reissue_of_id, claim, surcharge) VALUES (?, '"
                    + ReceiptStatus.GENERATED + "', ?, ?, ?)";
    private static final String SELECT_RECEIPTS_BY_IDS =
            "SELECT id, client_id, receipt_batch_id, status, return_reason, reissue_of_id, claim, surcharge"
                    + " FROM receipt WHERE id IN (:ids) ORDER BY id";
    private static final String KEEP_PAYER = "UPDATE receipt SET payer_name = ?, payer_nif = ? WHERE client_id = ? AND created_at > ?";
    private static final String PURGE_PAYERS =
            "UPDATE receipt SET payer_name = NULL, payer_nif = NULL WHERE payer_name IS NOT NULL AND created_at <= ?";
    private static final String SELECT_PAYERS =
            "SELECT DISTINCT client_id, payer_name, payer_nif FROM receipt"
                    + " WHERE client_id IN (:ids) AND payer_name IS NOT NULL";
    private static final String SELECT_IDS_BY_STATUS = "SELECT id FROM receipt WHERE status = ? ORDER BY id";
    private static final String SELECT_IDS_BY_BATCH = "SELECT id FROM receipt WHERE receipt_batch_id = ? ORDER BY id";
    private static final String ASSIGN_BATCH =
            "UPDATE receipt SET receipt_batch_id = :batchId, status = '" + ReceiptStatus.ISSUED + "'"
                    + " WHERE id IN (:ids) AND receipt_batch_id IS NULL AND status = '" + ReceiptStatus.GENERATED + "'";

    private static final String RETURN_RECEIPT =
            "UPDATE receipt SET status = '" + ReceiptStatus.RETURNED + "', return_reason = ?"
                    + " WHERE id = ? AND receipt_batch_id = ? AND status = '" + ReceiptStatus.ISSUED + "'";
    private static final String COLLECT_ISSUED =
            "UPDATE receipt SET status = '" + ReceiptStatus.COLLECTED + "'"
                    + " WHERE receipt_batch_id = ? AND status = '" + ReceiptStatus.ISSUED + "'";
    private static final String RECLAIM_RECEIPT =
            "UPDATE receipt SET status = '" + ReceiptStatus.RECLAIMED + "'"
                    + " WHERE id = ? AND status = '" + ReceiptStatus.RETURNED + "'";
    private static final String SELECT_RECLAIMED_WITHOUT_REISSUE =
            "SELECT r.id, r.client_id, r.receipt_batch_id, r.status, r.return_reason, r.reissue_of_id, r.claim,"
                    + " r.surcharge FROM receipt r WHERE r.status = '" + ReceiptStatus.RECLAIMED + "'"
                    + " AND NOT EXISTS (SELECT 1 FROM receipt n WHERE n.reissue_of_id = r.id) ORDER BY r.id";
    private static final String EXISTS_REISSUE_OF =
            "SELECT EXISTS(SELECT 1 FROM receipt WHERE reissue_of_id = ?)";

    private static final String INSERT_BATCH = "INSERT INTO receipt_batch (bank_code) VALUES (?)";
    private static final String SELECT_BATCHES = "SELECT id, bank_code, created_at FROM receipt_batch";

    private static final String INSERT_INTAKE =
            "INSERT INTO intake (date, bank, receipt_batch_id, file_name, file_content) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_INTAKE_BY_BATCH =
            "SELECT id, receipt_batch_id, date, file_name FROM intake WHERE receipt_batch_id = ?";
    private static final String SELECT_INTAKE_FILE =
            "SELECT file_name, file_content FROM intake WHERE receipt_batch_id = ?";

    private static final RowMapper<Receipt> MAPPER = (rs, rowNum) -> new Receipt(
            rs.getLong("id"),
            rs.getLong("client_id"),
            rs.getObject("receipt_batch_id", Long.class),
            ReceiptStatus.valueOf(rs.getString("status")),
            rs.getString("return_reason"),
            rs.getObject("reissue_of_id", Long.class),
            rs.getInt("claim"),
            rs.getBigDecimal("surcharge")
    );

    private static final RowMapper<ReceiptBatch> BATCH_MAPPER = (rs, rowNum) -> new ReceiptBatch(
            rs.getLong("id"),
            rs.getString("bank_code"),
            rs.getObject("created_at", LocalDateTime.class)
    );

    private static final RowMapper<Intake> INTAKE_MAPPER = (rs, rowNum) -> new Intake(
            rs.getLong("id"),
            rs.getLong("receipt_batch_id"),
            rs.getObject("date", LocalDate.class),
            rs.getString("file_name")
    );

    private static final RowMapper<IntakeFile> INTAKE_FILE_MAPPER = (rs, rowNum) -> new IntakeFile(
            rs.getString("file_name"),
            rs.getBytes("file_content")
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
    public long insertReissue(long clientId, long reissueOfId, int claim, BigDecimal surcharge) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_REISSUE, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, clientId);
            ps.setLong(2, reissueOfId);
            ps.setInt(3, claim);
            ps.setBigDecimal(4, surcharge);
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
    public Optional<ReceiptBatch> findBatch(long batchId) {
        return jdbc.query(SELECT_BATCHES + " WHERE id = ?", BATCH_MAPPER, batchId).stream().findFirst();
    }

    @Override
    public List<ReceiptBatch> findBatches() {
        return jdbc.query(SELECT_BATCHES + " ORDER BY id DESC", BATCH_MAPPER);
    }

    @Override
    public int assignBatch(Collection<Long> receiptIds, long batchId) {
        if (receiptIds.isEmpty()) {
            return 0;
        }
        return namedJdbc.update(ASSIGN_BATCH, Map.of("batchId", batchId, "ids", receiptIds));
    }

    @Override
    public long insertIntake(long batchId, String bank, LocalDate date, IntakeFile file) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_INTAKE, Statement.RETURN_GENERATED_KEYS);
            ps.setObject(1, date);
            ps.setString(2, bank);
            ps.setLong(3, batchId);
            ps.setString(4, file.fileName());
            ps.setBytes(5, file.content());
            return ps;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    @Override
    public Optional<Intake> findIntakeByBatch(long batchId) {
        return jdbc.query(SELECT_INTAKE_BY_BATCH, INTAKE_MAPPER, batchId).stream().findFirst();
    }

    @Override
    public Optional<IntakeFile> findIntakeFile(long batchId) {
        return jdbc.query(SELECT_INTAKE_FILE, INTAKE_FILE_MAPPER, batchId).stream().findFirst();
    }

    @Override
    public boolean returnReceipt(long receiptId, long batchId, String reason) {
        return jdbc.update(RETURN_RECEIPT, reason, receiptId, batchId) == 1;
    }

    @Override
    public int collectIssued(long batchId) {
        return jdbc.update(COLLECT_ISSUED, batchId);
    }

    @Override
    public boolean reclaim(long receiptId) {
        return jdbc.update(RECLAIM_RECEIPT, receiptId) == 1;
    }

    @Override
    public List<Receipt> findReclaimedWithoutReissue() {
        return jdbc.query(SELECT_RECLAIMED_WITHOUT_REISSUE, MAPPER);
    }

    @Override
    public boolean existsReissueOf(long receiptId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTS_REISSUE_OF, Boolean.class, receiptId));
    }

    @Override
    public void keepPayer(long clientId, PayerDto payer, LocalDateTime issuedAfter) {
        jdbc.update(KEEP_PAYER, payer.name(), payer.nif(), clientId, Timestamp.valueOf(issuedAfter));
    }

    @Override
    public int purgePayers(LocalDateTime issuedUntil) {
        return jdbc.update(PURGE_PAYERS, Timestamp.valueOf(issuedUntil));
    }

    @Override
    public Map<Long, PayerDto> findPayers(Collection<Long> clientIds) {
        if (clientIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, PayerDto> payers = new HashMap<>();
        namedJdbc.query(SELECT_PAYERS, Map.of("ids", clientIds), rs -> {
            payers.put(rs.getLong("client_id"), new PayerDto(rs.getString("payer_name"), rs.getString("payer_nif")));
        });
        return payers;
    }
}
