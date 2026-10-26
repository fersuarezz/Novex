package giis.ips.repository.pass;

import giis.ips.domain.model.facility.FacilityType;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.service.pass.PassDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class JdbcPassDao implements PassDao {

    private static final String SELECT_PASSES = "SELECT id, remaining_uses, bought_at, facility_type, user_id, payment_id FROM pass";

    private static final RowMapper<PassEntity> ENTITY_MAPPER = (rs, rowNum) -> new PassEntity(
            rs.getLong("id"),
            rs.getInt("remaining_uses"),
            rs.getObject("bought_at", LocalDateTime.class),
            rs.getString("facility_type"),
            rs.getLong("user_id"),
            rs.getLong("payment_id")
    );

    private final JdbcTemplate jdbc;

    @Override
    public long addPass(long userId, FacilityType facilityType, int uses, long paymentId) {
        Long id = jdbc.queryForObject("INSERT INTO pass (user_id, facility_type, remaining_uses, payment_id) values (?, ?, ?, ?) RETURNING id",
                Long.class, userId, facilityType.name(), uses, paymentId);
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
    public List<PassDto> getPassesByUserId(long userId) {
        return jdbc.query(SELECT_PASSES + " WHERE user_id = ? ORDER BY bought_at DESC, id DESC", ENTITY_MAPPER, userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    private PassDto toDto(PassEntity entity) {
        return new PassDto(
                entity.id(),
                entity.remainingUses(),
                entity.boughtAt(),
                FacilityType.valueOf(entity.facilityType()),
                entity.userId(),
                entity.paymentId()
        );
    }
}
