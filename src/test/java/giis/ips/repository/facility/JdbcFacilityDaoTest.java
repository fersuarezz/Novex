package giis.ips.repository.facility;

import org.springframework.dao.DuplicateKeyException;
import giis.ips.domain.model.facility.NewFacilityDto;
import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.facility.FacilityDto;
import giis.ips.domain.model.facility.map.FacilityMapDto;
import giis.ips.domain.model.facility.BookType;
import giis.ips.domain.model.facility.FacilityTypeDto;
import giis.ips.domain.model.facility.pool.PoolMeasurementDto;
import giis.ips.service.facility.FacilityDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcFacilityDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/teams-test-data.sql"})
class JdbcFacilityDaoTest {
    private static final FacilityTypeDto POOL = new FacilityTypeDto("POOL", BookType.INDIVIDUAL);

    @Autowired
    private FacilityDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void getAllDevuelveInstalaciones() {
        List<FacilityDto> libres = dao.getAll();

        assertFalse(libres.isEmpty());
    }

    @Test
    void getAllPoolsDevuelveSoloPiscinas() {
        List<FacilityDto> piscinas = dao.getAllPools();

        assertEquals(1, piscinas.size());
        assertEquals("Piscina Municipal Centro", piscinas.get(0).name());
        assertEquals(POOL, piscinas.get(0).type());
    }

    @Test
    void getByIdDevuelveLaInstalacion() {
        FacilityDto piscina = dao.getById(1).orElseThrow();

        assertEquals("Piscina Municipal Centro", piscina.name());
        assertEquals(POOL, piscina.type());
        assertEquals(1L, piscina.teamId());
    }

    @Test
    void getByIdDevuelveElAforoDeLaInstalacion() {
        assertEquals(60, dao.getById(1).orElseThrow().capacity());
        assertEquals(8, dao.getById(6).orElseThrow().capacity());
    }

    @Test
    void getByIdDeInstalacionInexistenteDevuelveVacio() {
        assertTrue(dao.getById(999).isEmpty());
    }

    @Test
    void measurePoolLevelsGuardaLaMedicion() {
        LocalDateTime instante = LocalDateTime.of(2026, 10, 14, 9, 30);

        dao.measurePoolLevels(new PoolMeasurementDto(null,
                new BigDecimal("7.40"), new BigDecimal("1.20"), new BigDecimal("105.00"),
                new BigDecimal("40.00"), new BigDecimal("250.00"), instante, 1L, 2L));

        var fila = jdbc.queryForMap("SELECT * FROM pool_measurement WHERE facility_id = 1");
        assertEquals(0, new BigDecimal("7.40").compareTo((BigDecimal) fila.get("ph")));
        assertEquals(0, new BigDecimal("250.00").compareTo((BigDecimal) fila.get("calcium_hardness")));
        assertEquals(2L, ((Number) fila.get("user_id")).longValue());
    }

    @Test
    void getPoolMeasurementsDevuelveLasMedicionesDeLaPiscinaDeMasRecienteAMasAntigua() {
        jdbc.update("""
                INSERT INTO pool_measurement (id, ph, free_chlorine, alcalinity, cyanuric_acid, calcium_hardness,
                                              measured_at, facility_id, user_id) VALUES
                    (1, 7.40, 1.20, 105.00, 40.00, 250.00, '2026-10-01 09:00:00', 1, 2),
                    (2, 9.50, 1.20, 105.00, 40.00, 250.00, '2026-10-02 09:00:00', 1, 3)
                """);

        List<PoolMeasurementDto> mediciones = dao.getPoolMeasurements(1);

        assertEquals(2, mediciones.size());
        PoolMeasurementDto ultima = mediciones.get(0);
        assertEquals(2L, ultima.id());
        assertEquals(0, new BigDecimal("9.50").compareTo(ultima.ph()));
        assertEquals(LocalDateTime.of(2026, 10, 2, 9, 0), ultima.measuredAt());
        assertEquals(1L, ultima.facilityId());
        assertEquals(3L, ultima.userId());
        assertEquals(1L, mediciones.get(1).id());
    }

    @Test
    void getPoolMeasurementsDeOtraInstalacionDevuelveVacio() {
        assertTrue(dao.getPoolMeasurements(5).isEmpty());
    }

    @Test
    void existsDevuelveTrueSiLaInstalacionExiste() {
        assertTrue(dao.exists(5));
    }

    @Test
    void existsDevuelveFalseSiLaInstalacionNoExiste() {
        assertFalse(dao.exists(999));
    }

    @Test
    void getFacilitiesForMapDevuelveTodasOrdenadasPorNombre() {
        List<FacilityMapDto> instalaciones = dao.getFacilitiesForMap();

        assertEquals(List.of("Gimnasio Municipal", "Piscina Municipal Centro", "Pistas de Padel"),
                instalaciones.stream().map(FacilityMapDto::name).toList());
    }

    @Test
    void getFacilitiesForMapDevuelveTipoUbicacionYContorno() {
        String contorno = "[[43.5314, -5.6427], [43.5312, -5.6425], [43.5311, -5.6429]]";
        jdbc.update("INSERT INTO facility_type (name, book_type) VALUES ('GYM', 'INDIVIDUAL')");
        jdbc.update("""
                INSERT INTO facility (id, name, type, capacity, latitude, longitude, outline)
                VALUES (8, 'Gimnasio Norte', 'GYM', 30, 43.531263, -5.642769, ?)
                """, contorno);

        FacilityMapDto gimnasio = dao.getFacilitiesForMap().stream()
                .filter(f -> f.id() == 8)
                .findFirst().orElseThrow();

        assertEquals("Gimnasio Norte", gimnasio.name());
        assertEquals(new FacilityTypeDto("GYM", BookType.INDIVIDUAL), gimnasio.type());
        assertEquals(43.531263, gimnasio.latitude());
        assertEquals(-5.642769, gimnasio.longitude());
        assertEquals(contorno, gimnasio.outline());
        assertEquals(30, gimnasio.capacity());
        assertTrue(gimnasio.isLocated());
    }

    @Test
    void elContornoDebeSerJsonValido() {
        jdbc.update("INSERT INTO facility_type (name, book_type) VALUES ('GYM', 'INDIVIDUAL')");

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO facility (id, name, type, capacity, outline) VALUES (9, 'Mal contorno', 'GYM', 30, '[[43.5, -5.6')
                """));
    }

    @Test
    void getFacilitiesForMapSinUbicacionDevuelveCoordenadasNulas() {
        FacilityMapDto piscina = dao.getFacilitiesForMap().stream()
                .filter(f -> f.id() == 1)
                .findFirst().orElseThrow();

        assertEquals(POOL, piscina.type());
        assertNull(piscina.latitude());
        assertNull(piscina.longitude());
        assertNull(piscina.outline());
        assertFalse(piscina.isLocated());
    }

    @Test
    void existsByNameEncuentraLaInstalacionSinDistinguirMayusculas() {
        assertTrue(dao.existsByName("Gimnasio Municipal"));
        assertTrue(dao.existsByName("gimnasio municipal"));
        assertFalse(dao.existsByName("Gimnasio"));
    }

    @Test
    void insertGuardaLaInstalacionSinEquipoYPuedeLeerse() {
        long id = dao.insert(new NewFacilityDto("Pista 5", "OTHER", 8));

        FacilityDto creada = dao.getById(id).orElseThrow();
        assertEquals("Pista 5", creada.name());
        assertEquals("OTHER", creada.type().name());
        assertEquals(8, creada.capacity());
        assertNull(creada.teamId());
    }

    @Test
    void insertRechazaUnNombreRepetido() {
        assertThrows(DuplicateKeyException.class, () -> dao.insert(new NewFacilityDto("Gimnasio Municipal", "OTHER", 8)));
    }

    @Test
    void insertRechazaUnTipoInexistente() {
        assertThrows(DataIntegrityViolationException.class, () -> dao.insert(new NewFacilityDto("Sauna", "SAUNA", 8)));
    }

    @Test
    void existsTypeByNameEncuentraLosTiposExistentes() {
        assertTrue(dao.existsTypeByName("POOL"));
        assertFalse(dao.existsTypeByName("SAUNA"));
    }

    @Test
    void insertTypeGuardaElTipoYApareceEnElListado() {
        dao.insertType(new FacilityTypeDto("SAUNA", BookType.COLLECTIVE, true));

        assertTrue(dao.getAllTypes().contains(new FacilityTypeDto("SAUNA", BookType.COLLECTIVE, true)));
        assertTrue(dao.existsTypeByName("SAUNA"));
    }

    @Test
    void unTipoNuevoSePuedeUsarEnUnaInstalacion() {
        dao.insertType(new FacilityTypeDto("SAUNA", BookType.INDIVIDUAL, false));

        FacilityDto creada = dao.getById(dao.insert(new NewFacilityDto("Sauna 1", "SAUNA", 6))).orElseThrow();

        assertEquals(new FacilityTypeDto("SAUNA", BookType.INDIVIDUAL, false), creada.type());
    }

    @Test
    void insertTypeRechazaUnNombreRepetido() {
        assertThrows(DuplicateKeyException.class, () -> dao.insertType(new FacilityTypeDto("POOL", BookType.INDIVIDUAL)));
    }

    @Test
    void elAforoMinimoSeGuardaConLaInstalacion() {
        dao.insertType(new FacilityTypeDto("FOOTBALL", BookType.COLLECTIVE));

        FacilityDto campo = dao.getById(dao.insert(new NewFacilityDto("Campo 1", "FOOTBALL", 32, 14))).orElseThrow();
        FacilityDto pista = dao.getById(dao.insert(new NewFacilityDto("Campo 2", "FOOTBALL", 32))).orElseThrow();

        assertEquals(14, campo.minCapacity());
        assertEquals(32, campo.capacity());
        assertEquals(null, pista.minCapacity());
        assertEquals(FacilityDto.DEFAULT_MIN_CAPACITY, pista.effectiveMinCapacity());
    }
}
