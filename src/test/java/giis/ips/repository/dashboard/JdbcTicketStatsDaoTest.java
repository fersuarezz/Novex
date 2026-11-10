package giis.ips.repository.dashboard;

import giis.ips.config.MariaDbTestConfig;
import giis.ips.domain.model.dashboard.DashboardFilter;
import giis.ips.domain.model.dashboard.DateRange;
import giis.ips.domain.model.dashboard.OpenedTicketsDto;
import giis.ips.domain.model.dashboard.TicketResolutionStatsDto;
import giis.ips.domain.model.ticket.TicketStatus;
import giis.ips.service.dashboard.TicketStatsDao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcTicketStatsDao.class, MariaDbTestConfig.class})
@Sql(scripts = {"/schema.sql", "/sql/dashboard-test-data.sql"})
class JdbcTicketStatsDaoTest {

    private static final DateRange OCTUBRE = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Autowired
    private TicketStatsDao dao;

    @Test
    void cuentaPorEstadoTodasLasIncidenciasSeAbrieranCuandoSeAbrieran() {
        assertEquals(Map.of(TicketStatus.OPEN, 1L, TicketStatus.ASSIGNED, 1L, TicketStatus.CLOSED, 4L),
                dao.countByStatus(DashboardFilter.NONE));
    }

    @Test
    void elFiltroPorInstalacionSoloCuentaLasSuyas() {
        assertEquals(Map.of(TicketStatus.OPEN, 1L, TicketStatus.ASSIGNED, 1L, TicketStatus.CLOSED, 2L),
                dao.countByStatus(new DashboardFilter(1L, "POOL", null)));
    }

    @Test
    void elFiltroPorTipoCuentaLasDeTodasSusInstalaciones() {
        assertEquals(Map.of(TicketStatus.CLOSED, 2L),
                dao.countByStatus(new DashboardFilter(null, "OTHER", null)));
    }

    @Test
    void lasAbiertasEnElRangoSeAgrupanPorDiaDeAperturaSegunComoEstanAhora() {
        // La 4 se abrió el 30 de septiembre y queda fuera; la 5 se abrió el día 31 y se cerró ya en noviembre
        assertEquals(List.of(
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 2), 0, 1),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 5), 1, 0),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 10), 0, 1),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 20), 0, 1),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 31), 0, 1)),
                dao.openedByDay(OCTUBRE, DashboardFilter.NONE));
    }

    @Test
    void lasAbiertasEnElRangoRespetanElFiltro() {
        assertEquals(List.of(
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 5), 1, 0),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 20), 0, 1),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 31), 0, 1)),
                dao.openedByDay(OCTUBRE, new DashboardFilter(1L, "POOL", null)));
        assertEquals(List.of(
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 2), 0, 1),
                        new OpenedTicketsDto(LocalDate.of(2026, 10, 10), 0, 1)),
                dao.openedByDay(OCTUBRE, new DashboardFilter(null, "OTHER", null)));
    }

    @Test
    void elTiempoMedioIncluyeLasCerradasElUltimoDiaYCuentaDesdeElPrimerEvento() {
        // 506 h (cerrada el 31 a las 10:00), 2 h y 6 h (sin eventos: desde las 00:00 de opened_on)
        TicketResolutionStatsDto stats = dao.resolutionStatsClosedIn(OCTUBRE, DashboardFilter.NONE);

        assertEquals(3, stats.closedCount());
        assertEquals(Duration.ofHours(506 + 2 + 6).dividedBy(3), stats.averageResolution());
    }

    @Test
    void elTiempoMedioRespetaElFiltro() {
        TicketResolutionStatsDto stats = dao.resolutionStatsClosedIn(OCTUBRE, new DashboardFilter(1L, "POOL", null));

        assertEquals(new TicketResolutionStatsDto(1, Duration.ofHours(2)), stats);
    }

    @Test
    void sinCerradasNoHayTiempoMedio() {
        DateRange agosto = new DateRange(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31));

        TicketResolutionStatsDto stats = dao.resolutionStatsClosedIn(agosto, DashboardFilter.NONE);

        assertEquals(0, stats.closedCount());
        assertNull(stats.averageResolution());
    }
}
