package giis.ips.repository.rental;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.rental.CompanyDto;
import giis.ips.service.rental.CompanyDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcCompanyDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/rentals-test-data.sql"})
class JdbcCompanyDaoTest {

    @Autowired
    private CompanyDao dao;

    @Test
    void findAllDaLasEmpresasPorNombre() {
        assertEquals(List.of("Deportes Norte S.L.", "Eventos Sur S.A.", "Gimnasios Este"),
                dao.findAll().stream().map(CompanyDto::name).toList());
    }

    @Test
    void findByIdDaSusDatos() {
        assertEquals(new CompanyDto(2, "Eventos Sur S.A.", "hola@sur.es", "A87654321"), dao.findById(2).orElseThrow());
    }

    @Test
    void findByIdDeUnaQueNoExisteDevuelveVacio() {
        assertTrue(dao.findById(99).isEmpty());
    }

    @Test
    void existsByCifSoloEncuentraLasGuardadas() {
        assertTrue(dao.existsByCif("A87654321"));
        assertFalse(dao.existsByCif("G22222222"));
    }

    @Test
    void insertGuardaLaEmpresa() {
        long id = dao.insert("Club Oeste", "oeste@oeste.es", "G22222222");

        assertEquals(new CompanyDto(id, "Club Oeste", "oeste@oeste.es", "G22222222"), dao.findById(id).orElseThrow());
    }

    @Test
    void noPuedeHaberDosEmpresasConElMismoCif() {
        assertThrows(DuplicateKeyException.class, () -> dao.insert("Otra", "otra@otra.es", "B12345678"));
    }
}
