package giis.ips.repository.pass;

import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassTypeDto;
import giis.ips.service.pass.PassDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Repository
public class JdbcPassDao implements PassDao {

    private static final String SELECT_PASSES = "SELECT id, remaining_uses, bought_at, facility_type, client_id, payment_id FROM pass";

    private static final RowMapper<PassEntity> ENTITY_MAPPER = (rs, rowNum) -> new PassEntity(
            rs.getLong("id"),
            rs.getInt("remaining_uses"),
            rs.getObject("bought_at", LocalDateTime.class),
            rs.getString("facility_type"),
            rs.getLong("client_id"),
            rs.getLong("payment_id")
    );

    private final JdbcTemplate jdbc;

    @Override
    public long addPass(long clientId, String facilityType, int uses, long paymentId) {
        Long id = jdbc.queryForObject("INSERT INTO pass (client_id, facility_type, remaining_uses, payment_id) values (?, ?, ?, ?) RETURNING id",
                Long.class, clientId, facilityType, uses, paymentId);
        return Objects.requireNonNull(id, "INSERT into pass returned a null id");
    }

    @Override
    public int useOnce(long passId) {
        return jdbc.update("UPDATE pass SET remaining_uses = remaining_uses - 1 WHERE id = ? AND remaining_uses > 0", passId);
    }

    @Override
    public Optional<Integer> usesRemaining(long passId) {
        return jdbc.query("SELECT remaining_uses FROM pass WHERE id = ?", (rs, rowNum) -> rs.getInt("remaining_uses"), passId)
                .stream()
                .findFirst();
    }

    @Override
    public List<PassDto> getPassesByClientId(long clientId) {
        return jdbc.query(SELECT_PASSES + " WHERE client_id = ? ORDER BY bought_at DESC, id DESC", ENTITY_MAPPER, clientId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<PassTypeDto> getPassTypes() {
        return jdbc.query("SELECT id, uses, base_price FROM pass_type ORDER BY uses",
                (rs, rowNum) -> new PassTypeDto(rs.getLong("id"), rs.getInt("uses"), rs.getBigDecimal("base_price")));
    }

    @Override
    public Map<Integer, BigDecimal> getPriceByUsesMap() {
        return getPassTypes().stream()
                .collect(Collectors.toMap(PassTypeDto::uses, PassTypeDto::basePrice));
    }

    @Override
    public long addPassType(int uses, BigDecimal basePrice) {
        Long id = jdbc.queryForObject("INSERT INTO pass_type (uses, base_price) values (?, ?) RETURNING id",
                Long.class, uses, basePrice);
        return Objects.requireNonNull(id, "INSERT into pass_type returned a null id");
    }

    @Override
    public int updatePassType(long passTypeId, int uses, BigDecimal basePrice) {
        return jdbc.update("UPDATE pass_type SET uses = ?, base_price = ? WHERE id = ?", uses, basePrice, passTypeId);
    }

    @Override
    public int deletePassType(long passTypeId) {
        return jdbc.update("DELETE FROM pass_type WHERE id = ?", passTypeId);
    }

    private PassDto toDto(PassEntity entity) {
        return new PassDto(
                entity.id(),
                entity.remainingUses(),
                entity.boughtAt(),
                entity.facilityType(),
                entity.clientId(),
                entity.paymentId()
        );
    }
}
