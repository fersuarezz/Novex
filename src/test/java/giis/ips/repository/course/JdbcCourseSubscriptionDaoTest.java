package giis.ips.repository.course;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.course.CourseSubscriptionDto;
import giis.ips.domain.model.course.EnrollmentCount;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.service.course.CourseSubscriptionDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcCourseSubscriptionDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/courses-test-data.sql"})
class JdbcCourseSubscriptionDaoTest {

    private static final long NATACION = 1L;
    private static final long PADEL = 2L;
    private static final long CARLA = 4L;
    private static final long DARIO = 5L;
    private static final long ELISA = 6L;
    private static final long FABIO = 7L;

    @Autowired
    private CourseSubscriptionDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void insertGuardaLaInscripcionConSuEstado() {
        long id = dao.insert(PADEL, DARIO, SubscriptionStatus.WAITLIST);

        CourseSubscriptionDto inscripcion = dao.findCurrent(PADEL, DARIO).orElseThrow();
        assertEquals(id, inscripcion.id());
        assertEquals(SubscriptionStatus.WAITLIST, inscripcion.status());
        assertNotNull(inscripcion.createdAt());
        assertNull(inscripcion.cancelledAt());
    }

    @Test
    void despuesDeUnaBajaSePuedeVolverAInscribirse() {
        dao.cancel(dao.findCurrent(NATACION, CARLA).orElseThrow().id());

        dao.insert(NATACION, CARLA, SubscriptionStatus.WAITLIST);

        assertEquals(SubscriptionStatus.WAITLIST, dao.findCurrent(NATACION, CARLA).orElseThrow().status());
    }

    @Test
    void findCurrentByClientDevuelveSusInscripcionesVigentes() {
        List<CourseSubscriptionDto> carla = dao.findCurrentByClient(CARLA);

        assertEquals(List.of(NATACION, PADEL), carla.stream().map(CourseSubscriptionDto::courseId).toList());
    }

    @Test
    void findFirstWaitingDesempataPorOrdenDeInsercion() {
        dao.cancel(dao.findCurrent(NATACION, ELISA).orElseThrow().id());

        assertEquals(FABIO, dao.findFirstWaiting(NATACION).orElseThrow().clientId());
    }

    @Test
    void findFirstWaitingDevuelveVacioSiNadieEspera() {
        assertTrue(dao.findFirstWaiting(PADEL).isEmpty());
    }

    @Test
    void countByCoursesCuentaLasPlazasOcupadasYLaListaDeEspera() {
        Map<Long, EnrollmentCount> conteo = dao.countByCourses(List.of(NATACION, PADEL));

        assertEquals(new EnrollmentCount(2, 2), conteo.get(NATACION));
        // La baja de Elisa (id 5) no cuenta ni como plaza ni como espera
        assertEquals(new EnrollmentCount(1, 0), conteo.get(PADEL));
    }

    @Test
    void countByCoursesSinIdentificadoresDevuelveVacio() {
        assertTrue(dao.countByCourses(List.of()).isEmpty());
    }

    @Test
    void waitlistPositionsAvanzaCuandoSaleAlguienDeLaCola() {
        dao.cancel(dao.findCurrent(NATACION, ELISA).orElseThrow().id());

        assertEquals(Map.of(NATACION, 1), dao.waitlistPositions(FABIO));
    }

    @Test
    void cancelUnaInscripcionYaCanceladaNoHaceNada() {
        assertFalse(dao.cancel(5L));
    }

    @Test
    void activatePasaDeListaDeEsperaAConPlaza() {
        long id = dao.findCurrent(NATACION, ELISA).orElseThrow().id();

        assertTrue(dao.activate(id));

        assertEquals(SubscriptionStatus.ACTIVE, dao.findCurrent(NATACION, ELISA).orElseThrow().status());
    }

    @Test
    void activateNoAfectaAInscripcionesQueNoEstanEnEspera() {
        assertFalse(dao.activate(1L)); // ya con plaza
        assertFalse(dao.activate(5L)); // baja
    }
}
