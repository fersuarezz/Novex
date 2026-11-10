package giis.ips.repository.pass;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.service.pass.PassDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcPassDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/passes-test-data.sql"})
class JdbcPassDaoTest {

    @Autowired
    private PassDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    // --- Bonos ---

    @Test
    void getPassesByClientIdDevuelveSoloLosDelClienteDelMasRecienteAlMasAntiguo() {
        List<PassDto> bonos = dao.getPassesByClientId(4);

        assertEquals(List.of(3L, 2L, 1L), bonos.stream().map(PassDto::id).toList());
    }

    @Test
    void getPassesByClientIdDevuelveLosDatosDelBono() {
        PassDto bono = dao.getPassesByClientId(5).get(0);

        assertEquals(new PassDto(4, 5, LocalDateTime.of(2026, 10, 20, 18, 30), "POOL", 5, 2), bono);
    }

    @Test
    void getPassesByClientIdDeUnClienteSinBonosDevuelveVacio() {
        jdbc.update("DELETE FROM `pass` WHERE client_id = 5");

        assertTrue(dao.getPassesByClientId(5).isEmpty());
    }

    @Test
    void addPassGuardaElBonoConTodosSusUsosSuPrecioYElPago() {
        long id = dao.addPass(5, "POOL", 10, new BigDecimal("18.00"), 1);

        PassDto bono = dao.getPassesByClientId(5).stream().filter(p -> p.id() == id).findFirst().orElseThrow();
        assertEquals(10, bono.remainingUses());
        assertEquals("POOL", bono.facilityType());
        assertEquals(1, bono.paymentId());
        assertEquals(new BigDecimal("18.00"), jdbc.queryForObject("SELECT price FROM `pass` WHERE id = ?", BigDecimal.class, id));
    }

    @Test
    void useOnceDescuentaUnUso() {
        assertEquals(1, dao.useOnce(1));

        assertEquals(Optional.of(2), dao.usesRemaining(1));
    }

    @Test
    void useOnceNoDescuentaDeUnBonoAgotado() {
        assertEquals(0, dao.useOnce(2));

        assertEquals(Optional.of(0), dao.usesRemaining(2));
    }

    @Test
    void usesRemainingDeUnBonoInexistenteDevuelveVacio() {
        assertEquals(Optional.empty(), dao.usesRemaining(999));
    }
}
