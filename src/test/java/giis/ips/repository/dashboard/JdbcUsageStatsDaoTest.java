package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.FacilityUsageDto;
import giis.ips.service.dashboard.UsageStatsDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcUsageStatsDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/dashboard-test-data.sql"})
class JdbcUsageStatsDaoTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Autowired
    private UsageStatsDao dao;

    @Test
    void cuentaLosUsosNoCanceladosDelRangoPorInstalacionReservableIncluidasLasQueNoTienen() {
        assertEquals(List.of(
                        new FacilityUsageDto(3, "Gimnasio", 0),
                        new FacilityUsageDto(1, "Piscina Cubierta", 2),
                        new FacilityUsageDto(2, "Pistas de Padel", 1)),
                dao.bookingsByFacility(OCTUBRE, DashboardFilter.NONE));
    }

    @Test
    void lasReservasRespetanElFiltro() {
        assertEquals(List.of(new FacilityUsageDto(1, "Piscina Cubierta", 2)),
                dao.bookingsByFacility(OCTUBRE, new DashboardFilter(1L, "POOL", null)));
        assertEquals(List.of(new FacilityUsageDto(3, "Gimnasio", 0), new FacilityUsageDto(2, "Pistas de Padel", 1)),
                dao.bookingsByFacility(OCTUBRE, new DashboardFilter(null, "OTHER", null)));
    }

    @Test
    void lasInstalacionesQueNoSeReservanNoAparecen() {
        assertEquals(List.of(), dao.bookingsByFacility(OCTUBRE, new DashboardFilter(null, "TENNIS", null)));
    }

    @Test
    void losSociosSonLosClientesActivos() {
        assertEquals(3, dao.countActiveMembers());
    }
}
