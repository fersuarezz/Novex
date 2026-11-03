package giis.ips.repository.client;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.service.client.ClientDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import giis.ips.domain.model.booking.PartnerDto;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcClientDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/courses-test-data.sql"})
class JdbcClientDaoTest {

    @Autowired
    private ClientDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void existsActiveEsVerdaderoParaUnClienteActivo() {
        assertTrue(dao.existsActive(4));
    }

    @Test
    void existsActiveEsFalsoParaUnClienteInactivo() {
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 4");

        assertFalse(dao.existsActive(4));
    }

    @Test
    void existsActiveEsFalsoParaUsuariosQueNoSonClientes() {
        assertFalse(dao.existsActive(1)); // administrador
        assertFalse(dao.existsActive(2)); // entrenador
    }

    @Test
    void existsActiveEsFalsoParaUnUsuarioInexistente() {
        assertFalse(dao.existsActive(999));
    }

    @Test
    void findActiveByNifsSoloDevuelveSociosActivos() {
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 5");

        // 12345678Z es el administrador, 44444444A está inactivo y 00000000T no existe
        assertEquals(List.of(new PartnerDto(4, "33333333P", "Carla Soto Mora")),
                dao.findActiveByNifs(List.of("12345678Z", "33333333P", "44444444A", "00000000T")));
        assertEquals(List.of(), dao.findActiveByNifs(List.of()));
    }
}
