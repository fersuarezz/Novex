package giis.ips.repository.pass;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.pass.PassDto;
import giis.ips.domain.model.pass.PassTypeDto;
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
import java.util.Map;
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
    void addPassGuardaElBonoConTodosSusUsosYElPago() {
        long id = dao.addPass(5, "POOL", 10, 1);

        PassDto bono = dao.getPassesByClientId(5).stream().filter(p -> p.id() == id).findFirst().orElseThrow();
        assertEquals(10, bono.remainingUses());
        assertEquals("POOL", bono.facilityType());
        assertEquals(1, bono.paymentId());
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

    // --- Tipos de bono ---

    @Test
    void getPassTypesDevuelveLosTiposDeMenosAMasUsos() {
        assertEquals(List.of(
                new PassTypeDto(2, 5, new BigDecimal("10.00")),
                new PassTypeDto(1, 10, new BigDecimal("18.00"))), dao.getPassTypes());
    }

    @Test
    void getPriceByUsesMapDevuelveElPrecioDeCadaNumeroDeUsos() {
        assertEquals(Map.of(5, new BigDecimal("10.00"), 10, new BigDecimal("18.00")), dao.getPriceByUsesMap());
    }

    @Test
    void addPassTypeCreaElTipo() {
        long id = dao.addPassType(20, new BigDecimal("32.50"));

        assertTrue(dao.getPassTypes().contains(new PassTypeDto(id, 20, new BigDecimal("32.50"))));
    }

    @Test
    void updatePassTypeCambiaUsosYPrecio() {
        assertEquals(1, dao.updatePassType(1, 12, new BigDecimal("20.00")));

        assertTrue(dao.getPassTypes().contains(new PassTypeDto(1, 12, new BigDecimal("20.00"))));
    }

    @Test
    void updatePassTypeDeUnTipoInexistenteNoCambiaNada() {
        assertEquals(0, dao.updatePassType(999, 12, new BigDecimal("20.00")));
    }

    @Test
    void deletePassTypeBorraElTipoSinTocarLosBonosComprados() {
        assertEquals(1, dao.deletePassType(1));

        assertEquals(List.of(new PassTypeDto(2, 5, new BigDecimal("10.00"))), dao.getPassTypes());
        assertEquals(3, dao.getPassesByClientId(4).size());
    }

    @Test
    void deletePassTypeDeUnTipoInexistenteNoBorraNada() {
        assertEquals(0, dao.deletePassType(999));

        assertEquals(2, dao.getPassTypes().size());
    }
}
