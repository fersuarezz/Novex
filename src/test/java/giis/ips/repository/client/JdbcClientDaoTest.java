package giis.ips.repository.client;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.booking.PartnerDto;
import giis.ips.domain.model.client.ClientDto;
import giis.ips.domain.model.user.UserDto;
import giis.ips.service.client.ClientDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import java.util.Map;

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

    @Test
    void getByIdDevuelveLosDatosDelCliente() {
        assertEquals(Optional.of(new ClientDto(4, "Carla", "Soto Mora", true, LocalDate.of(1990, 5, 14),
                "ES9121000418450200051332", null)), dao.getById(4));
    }

    @Test
    void getByIdDevuelveTambienClientesInactivosYSuFamilia() {
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 4");
        jdbc.update("INSERT INTO family (id) VALUES (1)");
        jdbc.update("UPDATE client SET family_id = 1 WHERE id = 4");

        ClientDto carla = dao.getById(4).orElseThrow();

        assertFalse(carla.active());
        assertEquals(1L, carla.familyId());
    }

    @Test
    void getByIdDeUnUsuarioQueNoEsClienteDevuelveVacio() {
        assertEquals(Optional.empty(), dao.getById(1));
        assertEquals(Optional.empty(), dao.getById(999));
    }

    @Test
    void hasFamilyEsVerdaderoSiOtroClienteComparteSuFamilia() {
        jdbc.update("INSERT INTO family (id) VALUES (1)");
        jdbc.update("UPDATE client SET family_id = 1 WHERE id IN (4, 5)");

        assertTrue(dao.hasFamily(4));
        assertTrue(dao.hasFamily(5));
        assertFalse(dao.hasFamily(6));
    }

    @Test
    void hasFamilyEsFalsoSiEsElUnicoDeSuFamilia() {
        jdbc.update("INSERT INTO family (id) VALUES (1)");
        jdbc.update("UPDATE client SET family_id = 1 WHERE id = 4");

        assertFalse(dao.hasFamily(4));
    }

    @Test
    void hasFamilyNoCuentaAUnFamiliarDadoDeBaja() {
        jdbc.update("INSERT INTO family (id) VALUES (1)");
        jdbc.update("UPDATE client SET family_id = 1 WHERE id IN (4, 5)");
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 5");

        assertFalse(dao.hasFamily(4));
    }

    @Test
    void hasFamilyBastaConQueSigaUnFamiliarActivo() {
        jdbc.update("INSERT INTO family (id) VALUES (1)");
        jdbc.update("UPDATE client SET family_id = 1 WHERE id IN (4, 5, 6)");
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 5");

        assertTrue(dao.hasFamily(4));
    }

    @Test
    void hasFamilyEsFalsoSinFamiliaOParaUnUsuarioInexistente() {
        assertFalse(dao.hasFamily(4));
        assertFalse(dao.hasFamily(999));
    }

    @Test
    void getIbansDevuelveElIbanDeCadaCliente() {
        assertEquals(Map.of(4L, "ES9121000418450200051332", 5L, "ES7921000813610123456789"),
                dao.getIbans(List.of(4L, 5L, 999L)));
    }

    @Test
    void getIbansSinIdentificadoresDevuelveVacio() {
        assertTrue(dao.getIbans(List.of()).isEmpty());
    }

    @Test
    void findAllDevuelveTodosLosClientesOrdenadosPorNombre() {
        jdbc.update("UPDATE `user` SET active = FALSE WHERE id = 5");

        assertEquals(List.of(
                new UserDto(4L, "Carla", "Soto Mora", true),
                new UserDto(5L, "Dario", "Lara Cano", false),
                new UserDto(6L, "Elisa", "Rey Sanz", true),
                new UserDto(7L, "Fabio", "Gil Pardo", true)), dao.findAll());
    }
}
