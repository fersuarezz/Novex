package giis.ips.repository.payment;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.service.payment.PaymentDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcPaymentDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/passes-test-data.sql"})
class JdbcPaymentDaoTest {

    @Autowired
    private PaymentDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void addPaymentGuardaElImporte() {
        long id = dao.addPayment(new BigDecimal("14.44"));

        assertEquals(new BigDecimal("14.44"),
                jdbc.queryForObject("SELECT amount FROM payment WHERE id = ?", BigDecimal.class, id));
    }

    @Test
    void addPaymentDevuelveUnIdentificadorNuevo() {
        long primero = dao.addPayment(BigDecimal.TEN);
        long segundo = dao.addPayment(BigDecimal.TEN);

        assertNotEquals(primero, segundo);
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM payment", Integer.class));
    }
}
