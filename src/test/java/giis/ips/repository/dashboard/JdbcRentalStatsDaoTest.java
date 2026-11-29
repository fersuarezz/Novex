package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.service.dashboard.RentalStatsDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcRentalStatsDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/rentals-test-data.sql"})
class JdbcRentalStatsDaoTest {

    private static final DateRange NOVIEMBRE = new DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

    @Autowired
    private RentalStatsDao dao;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void cuentaElPrecioYLasReservasCanceladasElDiaDelPagoAunqueSeCancelaraYNoLaFianza() {
        // El del día 20 canceló 2 reservas: 480 + 2 × 3
        assertEquals(Map.of(
                        LocalDate.of(2026, 11, 10), new BigDecimal("480.00"),
                        LocalDate.of(2026, 11, 20), new BigDecimal("486.00"),
                        LocalDate.of(2026, 11, 21), new BigDecimal("480.00")),
                dao.revenueByDay(NOVIEMBRE, DashboardFilter.NONE));
    }

    @Test
    void loDescontadoDeLaFianzaCuentaElDiaQueSeReviso() {
        jdbc.update("UPDATE facility_rental SET deposit_deduction = 120.50, deposit_resolved_at = '2026-11-20 18:00:00'"
                + " WHERE id = 1");

        assertEquals(new BigDecimal("606.50"), dao.revenueByDay(NOVIEMBRE, DashboardFilter.NONE)
                .get(LocalDate.of(2026, 11, 20)));
    }

    @Test
    void filtraPorInstalacionYPorTipo() {
        assertEquals(Map.of(LocalDate.of(2026, 11, 21), new BigDecimal("480.00")),
                dao.revenueByDay(NOVIEMBRE, new DashboardFilter(5L, null, null)));
        assertEquals(2, dao.revenueByDay(NOVIEMBRE, new DashboardFilter(null, "COURT", null)).size());
    }
}
