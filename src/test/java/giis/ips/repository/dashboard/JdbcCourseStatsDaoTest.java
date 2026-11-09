package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.CourseEnrolmentDto;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.service.dashboard.CourseStatsDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcCourseStatsDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/dashboard-test-data.sql"})
class JdbcCourseStatsDaoTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Autowired
    private CourseStatsDao dao;

    @Test
    void laRecaudacionSoloSumaLasCuotasDeCursosDeRecibosCobradosPorFechaDeValorEnElRango() {
        // 85,50 € en total; no cuentan recibos devueltos, emitidos o generados, ni competiciones, ni noviembre
        assertEquals(Map.of(
                        LocalDate.of(2026, 10, 1), new BigDecimal("30.00"),
                        LocalDate.of(2026, 10, 16), new BigDecimal("25.50"),
                        LocalDate.of(2026, 10, 31), new BigDecimal("30.00")),
                dao.collectedRevenueByDay(OCTUBRE, DashboardFilter.NONE));
    }

    @Test
    void laRecaudacionRespetaElFiltro() {
        assertEquals(Map.of(LocalDate.of(2026, 10, 16), new BigDecimal("25.50")),
                dao.collectedRevenueByDay(OCTUBRE, new DashboardFilter(2L, "OTHER")));
        assertEquals(Map.of(LocalDate.of(2026, 10, 1), new BigDecimal("30.00"), LocalDate.of(2026, 10, 31), new BigDecimal("30.00")),
                dao.collectedRevenueByDay(OCTUBRE, new DashboardFilter(null, "POOL")));
    }

    @Test
    void lasInscripcionesNuevasNoCuentanCanceladasNiCompeticiones() {
        assertEquals(3, dao.newEnrolments(OCTUBRE, DashboardFilter.NONE));
        assertEquals(1, dao.newEnrolments(OCTUBRE, new DashboardFilter(2L, "OTHER")));
    }

    @Test
    void soloAparecenLosCursosQueSeImpartenEnElRangoConSusInscripcionesActuales() {
        assertEquals(List.of(
                        new CourseEnrolmentDto(1, "Natacion", 10, 2, 1),
                        new CourseEnrolmentDto(2, "Padel", 4, 1, 0)),
                dao.enrolmentsByCourse(OCTUBRE, DashboardFilter.NONE));
    }

    @Test
    void losCursosRespetanElFiltro() {
        assertEquals(List.of(new CourseEnrolmentDto(1, "Natacion", 10, 2, 1)),
                dao.enrolmentsByCourse(OCTUBRE, new DashboardFilter(null, "POOL")));
    }
}
