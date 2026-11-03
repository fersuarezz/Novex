package giis.ips.repository.payment;

import giis.ips.domain.model.payment.PaymentDto;
import giis.ips.service.payment.PaymentDao;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@RequiredArgsConstructor
@Repository
public class JdbcPaymentDao implements PaymentDao {

    private static final String SELECT_PAYMENTS = "SELECT id, amount, created_at FROM payment";

    private static final RowMapper<PaymentEntity> ENTITY_MAPPER = (rs, rowNum) -> new PaymentEntity(
            rs.getLong("id"),
            rs.getBigDecimal("amount"),
            rs.getObject("created_at", LocalDateTime.class)
    );

    private final JdbcTemplate jdbc;

    @Override
    public long addPayment(BigDecimal amount) {
        Long id = jdbc.queryForObject("INSERT INTO payment (amount) values (?) RETURNING id",
                Long.class, amount);
        return Objects.requireNonNull(id, "INSERT into payment returned a null id");
    }

    private PaymentDto toDto(PaymentEntity entity) {
        return new PaymentDto(
                entity.id(),
                entity.amount(),
                entity.createdAt()
        );
    }
}
